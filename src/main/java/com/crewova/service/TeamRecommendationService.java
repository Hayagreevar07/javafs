package com.crewova.service;

import com.crewova.dto.CreateProjectRequest;
import com.crewova.model.*;
import com.crewova.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TeamRecommendationService {

    private final ProjectRepository projectRepository;
    private final ProjectTaskRepository taskRepository;
    private final ProjectTemplateRepository templateRepository;
    private final FreelancerProfileRepository freelancerRepository;
    private final UserAccountRepository userRepository;

    public TeamRecommendationService(ProjectRepository projectRepository,
                                     ProjectTaskRepository taskRepository,
                                     ProjectTemplateRepository templateRepository,
                                     FreelancerProfileRepository freelancerRepository,
                                     UserAccountRepository userRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.templateRepository = templateRepository;
        this.freelancerRepository = freelancerRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Project createProjectWithRecommendedTeam(CreateProjectRequest req) {
        UserAccount client = userRepository.findById(req.getClientId())
                .orElseThrow(() -> new IllegalArgumentException("Client not found: " + req.getClientId()));

        Project project = new Project();
        project.setClient(client);
        project.setTitle(req.getTitle());
        project.setDescription(req.getDescription());
        project.setTemplateId(req.getTemplateId());
        project.setBudget(req.getBudget());
        project.setRemainingBudget(req.getBudget());
        project.setDeadline(req.getDeadline());
        if (req.getPaymentModel() != null && !req.getPaymentModel().isBlank()) {
            project.setPaymentModel(PaymentModel.valueOf(req.getPaymentModel().toUpperCase()));
        } else {
            project.setPaymentModel(PaymentModel.HOURLY);
        }
        project.setStatus(ProjectStatus.RECOMMENDED);
        if (req.getRequiredSkills() != null) {
            project.setRequiredSkills(new HashSet<>(req.getRequiredSkills()));
        }
        project = projectRepository.save(project);

        List<ProjectTask> tasks = instantiateTasks(project, req);
        recommendTeamForTasks(project, tasks);

        return projectRepository.save(project);
    }

    private List<ProjectTask> instantiateTasks(Project project, CreateProjectRequest req) {
        List<ProjectTask> tasks = new ArrayList<>();
        if (req.getTemplateId() != null) {
            ProjectTemplate template = templateRepository.findById(req.getTemplateId())
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + req.getTemplateId()));
            Map<Integer, ProjectTask> byOrder = new HashMap<>();
            for (TemplateTask tt : template.getTasks()) {
                ProjectTask pt = new ProjectTask();
                pt.setProject(project);
                pt.setTitle(tt.getTitle());
                pt.setDescription(tt.getDescription());
                pt.setRequiredSkill(tt.getRequiredSkill());
                pt.setEstimatedHours(tt.getEstimatedHours());
                pt.setTaskLevel(tt.getTaskLevel());
                pt.setCapacitySize(tt.getCapacitySize());
                pt.setBeginnerFriendly(tt.isBeginnerFriendly());
                pt.setOrderIndex(tt.getOrderIndex());
                pt.setStatus(TaskStatus.UNASSIGNED);
                pt = taskRepository.save(pt);
                byOrder.put(tt.getOrderIndex(), pt);
                tasks.add(pt);
                project.getRequiredSkills().add(tt.getRequiredSkill());
            }
            for (TemplateTask tt : template.getTasks()) {
                if (tt.getDependsOnOrderIndex() != null && byOrder.containsKey(tt.getDependsOnOrderIndex())) {
                    ProjectTask pt = byOrder.get(tt.getOrderIndex());
                    pt.setDependsOnTaskId(byOrder.get(tt.getDependsOnOrderIndex()).getId());
                    taskRepository.save(pt);
                }
            }
        } else {
            // Smart Auto-Task Breakdown: infer skills from title/description + explicit skills and decompose into phased DAG tasks
            LinkedHashSet<String> inferredSkills = inferSkills(project.getTitle(), project.getDescription(), req.getRequiredSkills());
            project.getRequiredSkills().addAll(inferredSkills);

            long days = Math.max(7, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), project.getDeadline()));
            double paceScale = days <= 12 ? 0.75 : 1.0;

            List<AutoTaskSpec> specs = buildSmartTaskSpecs(project.getTitle(), inferredSkills, paceScale);
            Map<Integer, ProjectTask> byOrder = new HashMap<>();
            for (AutoTaskSpec spec : specs) {
                ProjectTask pt = new ProjectTask();
                pt.setProject(project);
                pt.setTitle(spec.title);
                pt.setDescription(spec.description);
                pt.setRequiredSkill(spec.skill);
                pt.setEstimatedHours(spec.hours);
                pt.setTaskLevel(spec.level);
                pt.setCapacitySize(spec.size);
                pt.setBeginnerFriendly(spec.beginnerFriendly);
                pt.setOrderIndex(spec.orderIndex);
                pt.setStatus(TaskStatus.UNASSIGNED);
                pt = taskRepository.save(pt);
                byOrder.put(spec.orderIndex, pt);
                tasks.add(pt);
            }
            for (AutoTaskSpec spec : specs) {
                if (spec.dependsOnOrder != null && byOrder.containsKey(spec.dependsOnOrder)) {
                    ProjectTask pt = byOrder.get(spec.orderIndex);
                    pt.setDependsOnTaskId(byOrder.get(spec.dependsOnOrder).getId());
                    taskRepository.save(pt);
                }
            }
        }
        return tasks;
    }

    private LinkedHashSet<String> inferSkills(String title, String desc, List<String> explicit) {
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        if (explicit != null) {
            explicit.stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(skills::add);
        }
        // If the client explicitly selected which parts/skills they need, respect their exact scope!
        if (!skills.isEmpty()) {
            return skills;
        }
        String text = ((title != null ? title : "") + " " + (desc != null ? desc : "")).toLowerCase();
        if (text.matches(".*(ui|ux|design|figma|wireframe|prototype).*")) skills.add("UI/UX Design");
        if (text.matches(".*(sql|mysql|database|schema|db).*")) skills.add("MySQL");
        if (text.matches(".*(api|backend|spring|java|microservice|server).*")) skills.add("Spring Boot");
        if (text.matches(".*(frontend|react|html|css|dashboard|storefront).*")) skills.add("React");
        if (text.matches(".*(python|ml|ai|etl|analytics).*")) skills.add("Python");
        if (text.matches(".*(cloud|devops|deploy|docker|ci).*")) skills.add("DevOps");
        if (text.matches(".*(qa|test|testing|audit).*")) skills.add("QA Testing");
        if (skills.isEmpty()) {
            skills.add("Spring Boot");
        }
        return skills;
    }

    private List<AutoTaskSpec> buildSmartTaskSpecs(String projectTitle, Set<String> skills, double paceScale) {
        List<AutoTaskSpec> specs = new ArrayList<>();
        int order = 1;
        Integer designOrder = null;
        Integer dbOrder = null;
        Integer backendOrder = null;

        if (skills.contains("UI/UX Design")) {
            designOrder = order++;
            specs.add(new AutoTaskSpec(designOrder, "UI/UX Wireframes & Component Design",
                    "Design user flows and responsive layouts for " + projectTitle,
                    "UI/UX Design", (int) Math.round(14 * paceScale), TaskLevel.MEDIUM, TaskCapacitySize.MEDIUM, false, null));
        }
        if (skills.contains("MySQL")) {
            dbOrder = order++;
            specs.add(new AutoTaskSpec(dbOrder, "Database Schema & Persistence Layer",
                    "Design normalized tables, constraints, and indexes for " + projectTitle,
                    "MySQL", (int) Math.round(12 * paceScale), TaskLevel.HIGH, TaskCapacitySize.SMALL, false, null));
        }
        if (skills.contains("Spring Boot") || skills.contains("Java") || skills.contains("REST API")) {
            String sk = skills.contains("Spring Boot") ? "Spring Boot" : (skills.contains("Java") ? "Java" : "REST API");
            backendOrder = order++;
            specs.add(new AutoTaskSpec(backendOrder, "Core Backend Services & REST API",
                    "Implement business logic, validation, and endpoints for " + projectTitle,
                    sk, (int) Math.round(24 * paceScale), TaskLevel.CRITICAL, TaskCapacitySize.LARGE, false, dbOrder));
        }
        if (skills.contains("React") || skills.contains("HTML/CSS")) {
            String sk = skills.contains("React") ? "React" : "HTML/CSS";
            int o = order++;
            specs.add(new AutoTaskSpec(o, "Interactive Frontend & API Integration",
                    "Build responsive client views and connect to backend APIs for " + projectTitle,
                    sk, (int) Math.round(20 * paceScale), TaskLevel.HIGH, TaskCapacitySize.LARGE, false, designOrder));
        }
        Set<String> covered = Set.of("UI/UX Design", "MySQL", "Spring Boot", "Java", "REST API", "React", "HTML/CSS", "QA Testing");
        for (String extra : skills) {
            if (!covered.contains(extra)) {
                int o = order++;
                specs.add(new AutoTaskSpec(o, extra + " Module & Integration",
                        "Deliver " + extra + " capabilities for " + projectTitle,
                        extra, (int) Math.round(16 * paceScale), TaskLevel.MEDIUM, TaskCapacitySize.MEDIUM, false, backendOrder));
            }
        }
        if (skills.contains("QA Testing")) {
            int o = order++;
            specs.add(new AutoTaskSpec(o, "End-to-End QA & Acceptance Testing",
                    "Execute test plan, verify edge cases, and validate deliverables for " + projectTitle,
                    "QA Testing", (int) Math.round(12 * paceScale), TaskLevel.LOW, TaskCapacitySize.SMALL, true, backendOrder));
        }
        return specs;
    }

    private record AutoTaskSpec(int orderIndex, String title, String description, String skill,
                                int hours, TaskLevel level, TaskCapacitySize size,
                                boolean beginnerFriendly, Integer dependsOnOrder) {}

    public void recommendTeamForTasks(Project project, List<ProjectTask> tasks) {
        List<FreelancerProfile> candidates = freelancerRepository.findByAvailabilityStatusNot(AvailabilityStatus.UNAVAILABLE);
        Map<Long, Integer> tentativeLoad = new HashMap<>();
        BigDecimal totalCost = BigDecimal.ZERO;

        int totalTemplateHours = Math.max(1, tasks.stream().mapToInt(ProjectTask::getEstimatedHours).sum());
        double totalCapacityWeight = Math.max(1.0, tasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());

        for (ProjectTask task : tasks) {
            BigDecimal taskBudgetShare = project.getBudget()
                    .multiply(BigDecimal.valueOf(task.getEstimatedHours()))
                    .divide(BigDecimal.valueOf(totalTemplateHours), 2, RoundingMode.HALF_UP);

            FreelancerProfile best = candidates.stream()
                    .filter(f -> f.hasSkill(task.getRequiredSkill()))
                    .max(Comparator.comparingDouble(f -> scoreCandidate(project, f, task, taskBudgetShare, tentativeLoad.getOrDefault(f.getId(), 0), totalCapacityWeight)))
                    .orElseGet(() -> candidates.stream()
                            .max(Comparator.comparingDouble(FreelancerProfile::getRating))
                            .orElse(null));

            if (best != null) {
                task.setAssignedFreelancer(best);
                BigDecimal cost = calculateTaskCost(project, task, best, totalCapacityWeight, 1.0);
                task.setEstimatedCost(cost);
                totalCost = totalCost.add(cost);
                tentativeLoad.merge(best.getId(), task.getEstimatedHours(), Integer::sum);
            } else {
                task.setEstimatedCost(taskBudgetShare);
                totalCost = totalCost.add(taskBudgetShare);
            }
            taskRepository.save(task);
        }

        project.setEstimatedCost(totalCost);
        int criticalDays = computeCriticalPathDays(tasks);
        project.setEstimatedCompletionDate(LocalDate.now().plusDays(Math.max(5, criticalDays)));

        recalculateSinglePointsOfFailure(tasks);
    }

    public BigDecimal calculateTaskCost(Project project, ProjectTask task, FreelancerProfile f,
                                        double totalCapacityWeight, double remainingFraction) {
        long daysUntilDeadline = Math.max(7, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), project.getDeadline()));
        double levelMult = task.getTaskLevel().getMultiplier();
        double capWeight = task.getCapacitySize().getWeight();
        BigDecimal rawCost;

        switch (project.getPaymentModel()) {
            case PER_TASK_FIXED -> rawCost = f.getHourlyRate()
                    .multiply(BigDecimal.valueOf(10.0 * levelMult * capWeight));
            case PER_MONTH -> {
                double months = Math.max(0.25, daysUntilDeadline / 30.0);
                double capacityShare = capWeight / Math.max(1.0, totalCapacityWeight);
                rawCost = f.getMonthlyRate()
                        .multiply(BigDecimal.valueOf(months * capacityShare * levelMult));
            }
            case PER_PROJECT_DEADLINE -> {
                double urgencyFactor = daysUntilDeadline <= 14 ? 1.15 : (daysUntilDeadline > 30 ? 0.95 : 1.0);
                double capacityShare = capWeight / Math.max(1.0, totalCapacityWeight);
                rawCost = f.getProjectRate()
                        .multiply(BigDecimal.valueOf(capacityShare * urgencyFactor * levelMult));
            }
            default -> rawCost = f.getHourlyRate().multiply(BigDecimal.valueOf(task.getEstimatedHours()));
        }

        return rawCost.multiply(BigDecimal.valueOf(remainingFraction)).setScale(2, RoundingMode.HALF_UP);
    }

    private double scoreCandidate(Project project, FreelancerProfile f, ProjectTask task, BigDecimal taskBudgetShare, int extraLoad, double totalCapacityWeight) {
        double score = 0.0;
        int remaining = f.getRemainingCapacityHours() - extraLoad;
        if (remaining >= task.getEstimatedHours()) {
            score += 40.0;
        } else if (remaining > 0) {
            score += 15.0;
        } else {
            score -= 25.0;
        }

        BigDecimal cost = calculateTaskCost(project, task, f, totalCapacityWeight, 1.0);
        if (cost.compareTo(taskBudgetShare) <= 0) {
            score += 30.0;
        } else {
            double ratio = taskBudgetShare.doubleValue() / Math.max(1.0, cost.doubleValue());
            score += 20.0 * ratio;
        }

        if (f.getPreferredBillingModel() == project.getPaymentModel()) {
            score += 10.0;
        }

        // Empower beginners on beginner-friendly individual tasks
        if (task.isBeginnerFriendly() && f.getExperienceLevel() == ExperienceLevel.BEGINNER) {
            score += 22.0;
        } else if (!task.isBeginnerFriendly() && f.getExperienceLevel() == ExperienceLevel.EXPERT) {
            score += 15.0;
        } else if (f.getExperienceLevel() == ExperienceLevel.INTERMEDIATE) {
            score += 10.0;
        }

        score += f.getRating() * 4.0;
        return score;
    }

    public void recalculateSinglePointsOfFailure(List<ProjectTask> tasks) {
        Set<FreelancerProfile> teamMembers = tasks.stream()
                .map(ProjectTask::getAssignedFreelancer)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (ProjectTask task : tasks) {
            if (task.getAssignedFreelancer() == null) {
                task.setSinglePointOfFailure(true);
            } else {
                long teamBackupCount = teamMembers.stream()
                        .filter(m -> !m.getId().equals(task.getAssignedFreelancer().getId()))
                        .filter(m -> m.hasSkill(task.getRequiredSkill()))
                        .count();
                task.setSinglePointOfFailure(teamBackupCount == 0);
            }
            taskRepository.save(task);
        }
    }

    public int computeCriticalPathDays(List<ProjectTask> tasks) {
        Map<Long, ProjectTask> byId = tasks.stream().collect(Collectors.toMap(ProjectTask::getId, t -> t));
        int maxChainHours = 0;
        for (ProjectTask t : tasks) {
            int chainHours = 0;
            ProjectTask cur = t;
            Set<Long> visited = new HashSet<>();
            while (cur != null && visited.add(cur.getId())) {
                chainHours += cur.getEstimatedHours();
                cur = cur.getDependsOnTaskId() != null ? byId.get(cur.getDependsOnTaskId()) : null;
            }
            maxChainHours = Math.max(maxChainHours, chainHours);
        }
        return (int) Math.ceil(maxChainHours / 5.0); // ~5 productive hrs/day
    }

    @Transactional
    public Project approveTeam(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectId));
        if (project.getStatus() == ProjectStatus.ACTIVE || project.getStatus() == ProjectStatus.COMPLETED) {
            return project;
        }
        List<ProjectTask> tasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(projectId);

        for (ProjectTask task : tasks) {
            if (task.getAssignedFreelancer() != null) {
                task.setStatus(TaskStatus.TODO);
                FreelancerProfile f = task.getAssignedFreelancer();
                f.setAllocatedHours(f.getAllocatedHours() + task.getEstimatedHours());
                if (f.getRemainingCapacityHours() <= 5) {
                    f.setAvailabilityStatus(AvailabilityStatus.BUSY);
                }
                freelancerRepository.save(f);
                taskRepository.save(task);
            }
        }
        project.setStatus(ProjectStatus.ACTIVE);
        return projectRepository.save(project);
    }
}
