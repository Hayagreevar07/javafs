package com.crewova.controller;

import com.crewova.dto.CreateProjectRequest;
import com.crewova.dto.ProjectDetailResponse;
import com.crewova.model.*;
import com.crewova.repository.*;
import com.crewova.service.ProjectRecoveryService;
import com.crewova.service.TeamRecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectRepository projectRepository;
    private final ProjectTaskRepository taskRepository;
    private final RecoveryPlanRepository recoveryPlanRepository;
    private final FreelancerProfileRepository freelancerRepository;
    private final UserAccountRepository userRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ProjectApplicationRepository applicationRepository;
    private final TeamRecommendationService teamService;
    private final ProjectRecoveryService recoveryService;

    public ProjectController(ProjectRepository projectRepository,
                             ProjectTaskRepository taskRepository,
                             RecoveryPlanRepository recoveryPlanRepository,
                             FreelancerProfileRepository freelancerRepository,
                             UserAccountRepository userRepository,
                             ChatMessageRepository chatMessageRepository,
                             ProjectApplicationRepository applicationRepository,
                             TeamRecommendationService teamService,
                             ProjectRecoveryService recoveryService) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.recoveryPlanRepository = recoveryPlanRepository;
        this.freelancerRepository = freelancerRepository;
        this.userRepository = userRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.applicationRepository = applicationRepository;
        this.teamService = teamService;
        this.recoveryService = recoveryService;
    }

    private boolean isClientOrOrg(Long actorUserId) {
        if (actorUserId == null) return true;
        return userRepository.findById(actorUserId)
                .map(u -> u.getRole() == UserRole.CLIENT || u.getRole() == UserRole.ORGANIZATION)
                .orElse(false);
    }

    @GetMapping
    public List<Project> listAll() {
        return projectRepository.findAllByOrderByCreatedAtDesc();
    }

    @GetMapping("/my-tasks/{freelancerId}")
    public List<Map<String, Object>> getMyTasks(@PathVariable Long freelancerId) {
        List<ProjectTask> tasks = taskRepository.findByAssignedFreelancerIdOrderByIdAsc(freelancerId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (ProjectTask t : tasks) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("task", t);
            m.put("projectId", t.getProject().getId());
            m.put("projectTitle", t.getProject().getTitle());
            m.put("projectDeadline", t.getProject().getDeadline());
            m.put("projectStatus", t.getProject().getStatus());
            result.add(m);
        }
        return result;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectDetailResponse> getProjectDetail(@PathVariable Long id) {
        return projectRepository.findById(id).map(project -> {
            List<ProjectTask> tasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(id);
            List<RecoveryPlan> plans = recoveryPlanRepository.findByProjectIdOrderByCreatedAtDesc(id);
            int spofCount = (int) tasks.stream().filter(ProjectTask::isSinglePointOfFailure).count();
            int beginnerCount = (int) tasks.stream()
                    .filter(t -> t.isBeginnerFriendly() && t.getAssignedFreelancer() != null
                            && t.getAssignedFreelancer().getExperienceLevel() == ExperienceLevel.BEGINNER)
                    .count();
            return ResponseEntity.ok(new ProjectDetailResponse(project, tasks, plans, spofCount, beginnerCount));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> createProject(@RequestBody CreateProjectRequest req,
                                           @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can post projects."));
        }
        Project project = teamService.createProjectWithRecommendedTeam(req);
        return getProjectDetail(project.getId());
    }

    @PostMapping("/{id}/approve-team")
    public ResponseEntity<?> approveTeam(@PathVariable Long id,
                                         @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can approve teams."));
        }
        teamService.approveTeam(id);
        return getProjectDetail(id);
    }

    @PutMapping("/tasks/{taskId}/reassign/{freelancerId}")
    public ResponseEntity<?> reassignTask(@PathVariable Long taskId,
                                          @PathVariable Long freelancerId,
                                          @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can reassign tasks."));
        }
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        FreelancerProfile fp = freelancerRepository.findById(freelancerId)
                .orElseThrow(() -> new IllegalArgumentException("Freelancer not found"));
        Project project = task.getProject();
        List<ProjectTask> allTasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId());
        double totalCapWeight = Math.max(1.0, allTasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());
        task.setAssignedFreelancer(fp);
        task.setMemberApprovalStatus(MemberApprovalStatus.PENDING_MEMBER);
        task.setEstimatedCost(teamService.calculateTaskCost(project, task, fp, totalCapWeight, 1.0));
        taskRepository.save(task);
        teamService.recalculateSinglePointsOfFailure(allTasks);
        BigDecimal totalCost = allTasks.stream()
                .map(t -> t.getEstimatedCost() != null ? t.getEstimatedCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        project.setEstimatedCost(totalCost);
        projectRepository.save(project);
        return getProjectDetail(project.getId());
    }

    @PutMapping("/tasks/{taskId}/progress")
    public ResponseEntity<ProjectTask> updateProgress(@PathVariable Long taskId, @RequestBody Map<String, Object> body) {
        return taskRepository.findById(taskId).map(task -> {
            int progress = ((Number) body.getOrDefault("progressPercent", task.getProgressPercent())).intValue();
            progress = Math.max(0, Math.min(100, progress));
            task.setProgressPercent(progress);
            if (body.containsKey("deliverableNotes")) {
                task.setDeliverableNotes((String) body.get("deliverableNotes"));
            }
            boolean submit = Boolean.TRUE.equals(body.get("submitForApproval"));
            if (submit || progress == 100) {
                task.setStatus(TaskStatus.SUBMITTED);
                task.setProgressPercent(100);
            } else if (progress > 0 && task.getStatus() == TaskStatus.TODO) {
                task.setStatus(TaskStatus.IN_PROGRESS);
            }
            return ResponseEntity.ok(taskRepository.save(task));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/tasks/{taskId}/approve")
    public ResponseEntity<?> approveTask(@PathVariable Long taskId,
                                         @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
                                         @RequestBody(required = false) Map<String, Object> body) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can approve deliverables."));
        }
        return taskRepository.findById(taskId).map(task -> {
            if (task.getStatus() == TaskStatus.APPROVED) {
                return ResponseEntity.ok(task);
            }
            task.setStatus(TaskStatus.APPROVED);
            task.setProgressPercent(100);
            if (body != null) {
                if (body.containsKey("feedback")) task.setClientFeedback((String) body.get("feedback"));
                if (body.containsKey("rating") && body.get("rating") != null) {
                    int r = ((Number) body.get("rating")).intValue();
                    task.setClientRating(r);
                    if (task.getAssignedFreelancer() != null) {
                        FreelancerProfile fp = task.getAssignedFreelancer();
                        int prevCount = fp.getCompletedTasksCount();
                        double newAvg = ((fp.getRating() * prevCount) + r) / (prevCount + 1.0);
                        fp.setRating(Math.round(newAvg * 10.0) / 10.0);
                        fp.setCompletedTasksCount(prevCount + 1);
                        fp.setAllocatedHours(Math.max(0, fp.getAllocatedHours() - task.getEstimatedHours()));
                        if (fp.getAvailabilityStatus() == AvailabilityStatus.BUSY && fp.getRemainingCapacityHours() > 5) {
                            fp.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
                        }
                        freelancerRepository.save(fp);
                    }
                }
            }
            ProjectTask saved = taskRepository.save(task);

            Project project = task.getProject();
            List<ProjectTask> all = taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId());
            boolean allApproved = all.stream().allMatch(t -> t.getStatus() == TaskStatus.APPROVED);
            if (allApproved) {
                project.setStatus(ProjectStatus.COMPLETED);
                projectRepository.save(project);
            }
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{projectId}/withdraw/{freelancerId}")
    public ResponseEntity<?> withdrawFreelancer(@PathVariable Long projectId, @PathVariable Long freelancerId) {
        try {
            RecoveryPlan plan = recoveryService.handleFreelancerWithdrawal(projectId, freelancerId);
            return ResponseEntity.ok(plan);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PostMapping("/recovery-plans/{planId}/approve")
    public ResponseEntity<?> approveRecoveryPlan(@PathVariable Long planId,
                                                 @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can approve recovery plans."));
        }
        return ResponseEntity.ok(recoveryService.approveRecoveryPlan(planId));
    }

    @PostMapping("/recovery-plans/{planId}/cancel")
    public ResponseEntity<?> cancelRecoveryPlan(@PathVariable Long planId,
                                                @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can cancel recovery plans."));
        }
        try {
            return ResponseEntity.ok(recoveryService.cancelRecoveryPlan(planId));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateProject(@PathVariable Long id,
                                           @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
                                           @RequestBody Map<String, Object> body) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can edit projects."));
        }
        return projectRepository.findById(id).map(project -> {
            if (body.containsKey("title")) project.setTitle((String) body.get("title"));
            if (body.containsKey("description")) project.setDescription((String) body.get("description"));
            if (body.containsKey("budget")) {
                BigDecimal b = new BigDecimal(body.get("budget").toString());
                project.setBudget(b);
                project.setRemainingBudget(b);
            }
            if (body.containsKey("deadline")) project.setDeadline(LocalDate.parse(body.get("deadline").toString()));
            if (body.containsKey("paymentModel")) {
                project.setPaymentModel(PaymentModel.valueOf(body.get("paymentModel").toString().toUpperCase()));
            }
            List<ProjectTask> tasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(id);
            double totalCapWeight = Math.max(1.0, tasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());
            BigDecimal totalCost = BigDecimal.ZERO;
            for (ProjectTask t : tasks) {
                if (t.getAssignedFreelancer() != null) {
                    BigDecimal c = teamService.calculateTaskCost(project, t, t.getAssignedFreelancer(), totalCapWeight, 1.0);
                    t.setEstimatedCost(c);
                    taskRepository.save(t);
                    totalCost = totalCost.add(c);
                }
            }
            project.setEstimatedCost(totalCost);
            projectRepository.save(project);
            return getProjectDetail(id);
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(@PathVariable Long id,
                                           @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can delete projects."));
        }
        return projectRepository.findById(id).map(project -> {
            List<ProjectTask> tasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(id);
            for (ProjectTask t : tasks) {
                if (t.getAssignedFreelancer() != null && t.getStatus() != TaskStatus.APPROVED && t.getStatus() != TaskStatus.UNASSIGNED) {
                    FreelancerProfile fp = t.getAssignedFreelancer();
                    fp.setAllocatedHours(Math.max(0, fp.getAllocatedHours() - t.getEstimatedHours()));
                    freelancerRepository.save(fp);
                }
            }
            applicationRepository.deleteAll(applicationRepository.findByProjectIdOrderByAppliedAtDesc(id));
            chatMessageRepository.deleteAll(chatMessageRepository.findByProjectIdOrderBySentAtAsc(id));
            recoveryPlanRepository.deleteAll(recoveryPlanRepository.findByProjectIdOrderByCreatedAtDesc(id));
            taskRepository.deleteAll(tasks);
            projectRepository.delete(project);
            return ResponseEntity.ok(Map.of("deleted", true, "projectId", id));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/tasks")
    public ResponseEntity<?> addTask(@PathVariable Long id,
                                     @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
                                     @RequestBody Map<String, Object> body) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can add tasks."));
        }
        return projectRepository.findById(id).map(project -> {
            List<ProjectTask> existing = taskRepository.findByProjectIdOrderByOrderIndexAsc(id);
            int nextOrder = existing.stream().mapToInt(ProjectTask::getOrderIndex).max().orElse(0) + 1;

            ProjectTask t = new ProjectTask();
            t.setProject(project);
            t.setTitle((String) body.get("title"));
            t.setDescription((String) body.getOrDefault("description", ""));
            t.setRequiredSkill((String) body.get("requiredSkill"));
            t.setEstimatedHours(((Number) body.getOrDefault("estimatedHours", 16)).intValue());
            t.setTaskLevel(TaskLevel.valueOf(((String) body.getOrDefault("taskLevel", "MEDIUM")).toUpperCase()));
            t.setCapacitySize(TaskCapacitySize.valueOf(((String) body.getOrDefault("capacitySize", "MEDIUM")).toUpperCase()));
            t.setBeginnerFriendly(Boolean.TRUE.equals(body.get("beginnerFriendly")));
            if (body.get("dependsOnTaskId") != null && !body.get("dependsOnTaskId").toString().isBlank()) {
                t.setDependsOnTaskId(Long.valueOf(body.get("dependsOnTaskId").toString()));
            }
            t.setOrderIndex(nextOrder);
            t.setStatus(project.getStatus() == ProjectStatus.ACTIVE ? TaskStatus.TODO : TaskStatus.UNASSIGNED);

            // Auto-assign best available freelancer for the new task
            final String requiredSkill = t.getRequiredSkill();
            FreelancerProfile chosen = freelancerRepository.findByAvailabilityStatusNot(AvailabilityStatus.UNAVAILABLE)
                    .stream()
                    .filter(f -> f.hasSkill(requiredSkill))
                    .max(Comparator.comparingDouble(FreelancerProfile::getRating))
                    .orElse(null);
            t.setAssignedFreelancer(chosen);
            ProjectTask savedTask = taskRepository.save(t);

            existing.add(savedTask);
            recalculateProjectTotals(project, existing);
            return getProjectDetail(id);
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/tasks/{taskId}")
    public ResponseEntity<?> updateTask(@PathVariable Long taskId,
                                        @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
                                        @RequestBody Map<String, Object> body) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can edit tasks."));
        }
        return taskRepository.findById(taskId).map(t -> {
            if (body.containsKey("title")) t.setTitle((String) body.get("title"));
            if (body.containsKey("description")) t.setDescription((String) body.get("description"));
            if (body.containsKey("requiredSkill")) t.setRequiredSkill((String) body.get("requiredSkill"));
            if (body.containsKey("estimatedHours")) t.setEstimatedHours(((Number) body.get("estimatedHours")).intValue());
            if (body.containsKey("taskLevel")) t.setTaskLevel(TaskLevel.valueOf(body.get("taskLevel").toString().toUpperCase()));
            if (body.containsKey("capacitySize")) t.setCapacitySize(TaskCapacitySize.valueOf(body.get("capacitySize").toString().toUpperCase()));
            if (body.containsKey("beginnerFriendly")) t.setBeginnerFriendly(Boolean.TRUE.equals(body.get("beginnerFriendly")));
            if (body.containsKey("dependsOnTaskId")) {
                Object dep = body.get("dependsOnTaskId");
                t.setDependsOnTaskId(dep == null || dep.toString().isBlank() ? null : Long.valueOf(dep.toString()));
            }
            taskRepository.save(t);
            Project project = t.getProject();
            recalculateProjectTotals(project, taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId()));
            return getProjectDetail(project.getId());
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<?> deleteTask(@PathVariable Long taskId,
                                        @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Client or Organization accounts can delete tasks."));
        }
        return taskRepository.findById(taskId).map(t -> {
            Project project = t.getProject();
            List<ProjectTask> all = taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId());
            for (ProjectTask other : all) {
                if (taskId.equals(other.getDependsOnTaskId())) {
                    other.setDependsOnTaskId(null);
                    taskRepository.save(other);
                }
            }
            if (t.getAssignedFreelancer() != null && t.getStatus() != TaskStatus.APPROVED && t.getStatus() != TaskStatus.UNASSIGNED) {
                FreelancerProfile fp = t.getAssignedFreelancer();
                fp.setAllocatedHours(Math.max(0, fp.getAllocatedHours() - t.getEstimatedHours()));
                freelancerRepository.save(fp);
            }
            taskRepository.delete(t);
            all.removeIf(item -> item.getId().equals(taskId));
            recalculateProjectTotals(project, all);
            return getProjectDetail(project.getId());
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/tasks/{taskId}/member-accept")
    public ResponseEntity<?> memberAcceptTask(@PathVariable Long taskId,
                                              @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        return taskRepository.findById(taskId).map(t -> {
            if (actorUserId != null && t.getAssignedFreelancer() != null
                    && !t.getAssignedFreelancer().getUser().getId().equals(actorUserId)) {
                return ResponseEntity.status(403).body(Map.of("error", "Only the assigned member can accept this task."));
            }
            t.setMemberApprovalStatus(MemberApprovalStatus.ACCEPTED);
            if (t.getProject().getStatus() == ProjectStatus.ACTIVE && t.getStatus() == TaskStatus.UNASSIGNED) {
                t.setStatus(TaskStatus.TODO);
            }
            return ResponseEntity.ok(taskRepository.save(t));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/tasks/{taskId}/member-decline")
    public ResponseEntity<?> memberDeclineTask(@PathVariable Long taskId,
                                               @RequestHeader(value = "X-User-Id", required = false) Long actorUserId) {
        return taskRepository.findById(taskId).map(t -> {
            FreelancerProfile current = t.getAssignedFreelancer();
            if (actorUserId != null && current != null && !current.getUser().getId().equals(actorUserId)) {
                return ResponseEntity.status(403).body(Map.of("error", "Only the assigned member can decline this task."));
            }
            Long declinedId = current != null ? current.getId() : -1L;
            if (current != null && t.getStatus() != TaskStatus.UNASSIGNED && t.getStatus() != TaskStatus.APPROVED) {
                current.setAllocatedHours(Math.max(0, current.getAllocatedHours() - t.getEstimatedHours()));
                freelancerRepository.save(current);
            }
            // Auto-assign next best available freelancer
            final String skill = t.getRequiredSkill();
            FreelancerProfile nextBest = freelancerRepository.findByAvailabilityStatusNot(AvailabilityStatus.UNAVAILABLE)
                    .stream()
                    .filter(f -> !f.getId().equals(declinedId))
                    .filter(f -> f.hasSkill(skill))
                    .max(Comparator.comparingDouble(FreelancerProfile::getRating))
                    .orElseGet(() -> freelancerRepository.findByAvailabilityStatusNot(AvailabilityStatus.UNAVAILABLE)
                            .stream()
                            .filter(f -> !f.getId().equals(declinedId))
                            .max(Comparator.comparingDouble(FreelancerProfile::getRating))
                            .orElse(null));

            t.setAssignedFreelancer(nextBest);
            t.setMemberApprovalStatus(nextBest != null ? MemberApprovalStatus.PENDING_MEMBER : MemberApprovalStatus.DECLINED);
            ProjectTask saved = taskRepository.save(t);
            Project project = t.getProject();
            recalculateProjectTotals(project, taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId()));
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    private void recalculateProjectTotals(Project project, List<ProjectTask> tasks) {
        double totalCapWeight = Math.max(1.0, tasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());
        BigDecimal totalCost = BigDecimal.ZERO;
        for (ProjectTask t : tasks) {
            if (t.getAssignedFreelancer() != null) {
                BigDecimal c = teamService.calculateTaskCost(project, t, t.getAssignedFreelancer(), totalCapWeight, 1.0);
                t.setEstimatedCost(c);
                taskRepository.save(t);
                totalCost = totalCost.add(c);
            }
        }
        teamService.recalculateSinglePointsOfFailure(tasks);
        project.setEstimatedCost(totalCost);
        projectRepository.save(project);
    }

    @GetMapping("/analytics/evaluation")
    public Map<String, Object> getEvaluationAnalytics() {
        List<Project> projects = projectRepository.findAll();
        List<ProjectTask> tasks = taskRepository.findAll();
        List<RecoveryPlan> plans = recoveryPlanRepository.findAll();

        BigDecimal totalCostSaved = plans.stream()
                .map(p -> p.getCostSavingsVsManual() != null ? p.getCostSavingsVsManual() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalDaysSaved = plans.stream().mapToInt(RecoveryPlan::getDaysSavedVsManual).sum();
        long spofCount = tasks.stream().filter(ProjectTask::isSinglePointOfFailure).count();
        long beginnerAssigned = tasks.stream()
                .filter(t -> t.getAssignedFreelancer() != null
                        && t.getAssignedFreelancer().getExperienceLevel() == ExperienceLevel.BEGINNER)
                .count();
        long recoveredTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.RECOVERED).count();

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalProjects", projects.size());
        metrics.put("totalTasks", tasks.size());
        metrics.put("recoveryPlansGenerated", plans.size());
        metrics.put("recoveredTasksCount", recoveredTasks);
        metrics.put("totalCostSavedVsManual", totalCostSaved);
        metrics.put("totalDaysSavedVsManual", totalDaysSaved);
        metrics.put("spofTasksIdentified", spofCount);
        metrics.put("beginnerOpportunitiesAssigned", beginnerAssigned);
        metrics.put("recoveryPlans", plans);
        return metrics;
    }
}
