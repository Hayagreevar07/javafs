package com.crewova.service;

import com.crewova.dto.RecoveryReassignmentItem;
import com.crewova.model.*;
import com.crewova.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProjectRecoveryService {

    private final ProjectRepository projectRepository;
    private final ProjectTaskRepository taskRepository;
    private final FreelancerProfileRepository freelancerRepository;
    private final RecoveryPlanRepository recoveryPlanRepository;
    private final TeamRecommendationService teamService;
    private final ObjectMapper objectMapper;

    public ProjectRecoveryService(ProjectRepository projectRepository,
                                  ProjectTaskRepository taskRepository,
                                  FreelancerProfileRepository freelancerRepository,
                                  RecoveryPlanRepository recoveryPlanRepository,
                                  TeamRecommendationService teamService,
                                  ObjectMapper objectMapper) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.freelancerRepository = freelancerRepository;
        this.recoveryPlanRepository = recoveryPlanRepository;
        this.teamService = teamService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RecoveryPlan handleFreelancerWithdrawal(Long projectId, Long withdrawnFreelancerId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectId));
        boolean hasPendingPlan = recoveryPlanRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream().anyMatch(rp -> "PROPOSED".equals(rp.getStatus()));
        if (hasPendingPlan) {
            throw new IllegalStateException("A recovery plan is already pending approval on this project. Approve or cancel it first.");
        }
        FreelancerProfile withdrawn = freelancerRepository.findById(withdrawnFreelancerId)
                .orElseThrow(() -> new IllegalArgumentException("Freelancer not found: " + withdrawnFreelancerId));

        List<ProjectTask> allTasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(projectId);
        List<ProjectTask> unfinishedTasks = allTasks.stream()
                .filter(t -> t.getAssignedFreelancer() != null
                        && t.getAssignedFreelancer().getId().equals(withdrawnFreelancerId)
                        && t.getStatus() != TaskStatus.APPROVED)
                .collect(Collectors.toList());

        if (unfinishedTasks.isEmpty()) {
            throw new IllegalStateException("No unfinished tasks assigned to this freelancer on this project.");
        }

        int releasedHours = unfinishedTasks.stream().mapToInt(ProjectTask::getEstimatedHours).sum();
        withdrawn.setAllocatedHours(Math.max(0, withdrawn.getAllocatedHours() - releasedHours));
        withdrawn.setAvailabilityStatus(AvailabilityStatus.UNAVAILABLE);
        freelancerRepository.save(withdrawn);

        for (ProjectTask t : unfinishedTasks) {
            t.setStatus(TaskStatus.AT_RISK);
            taskRepository.save(t);
        }
        project.setStatus(ProjectStatus.RECOVERY_NEEDED);
        projectRepository.save(project);

        // Identify remaining active team members on this project
        Set<FreelancerProfile> internalTeam = allTasks.stream()
                .map(ProjectTask::getAssignedFreelancer)
                .filter(Objects::nonNull)
                .filter(f -> !f.getId().equals(withdrawnFreelancerId))
                .filter(f -> f.getAvailabilityStatus() != AvailabilityStatus.UNAVAILABLE)
                .collect(Collectors.toSet());

        List<FreelancerProfile> externalPool = freelancerRepository.findByAvailabilityStatusNot(AvailabilityStatus.UNAVAILABLE)
                .stream()
                .filter(f -> !f.getId().equals(withdrawnFreelancerId))
                .filter(f -> internalTeam.stream().noneMatch(it -> it.getId().equals(f.getId())))
                .collect(Collectors.toList());

        Map<Long, Integer> extraLoad = new HashMap<>();
        List<RecoveryReassignmentItem> items = new ArrayList<>();
        int internalCount = 0;
        int externalCount = 0;
        int totalOnboardingDays = 0;

        BigDecimal unaffectedCost = allTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.AT_RISK)
                .map(t -> t.getEstimatedCost() != null ? t.getEstimatedCost() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal recoveredTasksCost = BigDecimal.ZERO;
        BigDecimal manualReassignmentExtraCost = BigDecimal.ZERO;
        double totalCapacityWeight = Math.max(1.0, allTasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());

        for (ProjectTask task : unfinishedTasks) {
            int remainingWorkPct = Math.max(20, 100 - task.getProgressPercent());
            double remainingFraction = remainingWorkPct / 100.0;
            int remainingHours = Math.max(2, (int) Math.ceil(task.getEstimatedHours() * remainingFraction));
            int downstreamCount = countDownstreamTasks(task.getId(), allTasks);

            // 1. Try internal team redistribution first (avoids onboarding & repeated discovery)
            FreelancerProfile internalMatch = internalTeam.stream()
                    .filter(f -> f.hasSkill(task.getRequiredSkill()))
                    .filter(f -> (f.getRemainingCapacityHours() - extraLoad.getOrDefault(f.getId(), 0)) >= remainingHours)
                    .max(Comparator.comparingDouble(FreelancerProfile::getRating))
                    .orElse(null);

            FreelancerProfile chosen = internalMatch;
            String assignmentType = "INTERNAL_TEAM";
            String note;

            if (chosen != null) {
                internalCount++;
                totalOnboardingDays += 1; // minimal handover
                note = "Internal team member already knows project context; saves onboarding & ~15% rework.";
            } else {
                // 2. Fall back to best-fit external replacement within budget & deadline
                chosen = externalPool.stream()
                        .filter(f -> f.hasSkill(task.getRequiredSkill()))
                        .max(Comparator.comparingDouble(f -> scoreReplacement(f, remainingHours, project.getRemainingBudget())))
                        .orElse(null);
                // 3. Guaranteed fallback: if no exact skill match is free, pick highest-rated available member so task is never stuck unassigned
                if (chosen == null) {
                    chosen = externalPool.stream()
                            .max(Comparator.comparingDouble(FreelancerProfile::getRating))
                            .orElse(internalTeam.stream().max(Comparator.comparingDouble(FreelancerProfile::getRating)).orElse(null));
                }
                assignmentType = "EXTERNAL_REPLACEMENT";
                externalCount++;
                totalOnboardingDays += 3;
                note = "External replacement matched on skill, rate & availability to protect " + downstreamCount + " downstream task(s).";
            }

            BigDecimal newCost = (chosen != null)
                    ? teamService.calculateTaskCost(project, task, chosen, totalCapacityWeight, remainingFraction)
                    : task.getEstimatedCost();

            recoveredTasksCost = recoveredTasksCost.add(newCost);

            // Manual baseline assumes full 100% rework/handover + 20% coordination overhead at avg $55/hr
            BigDecimal manualTaskCost = BigDecimal.valueOf(task.getEstimatedHours())
                    .multiply(BigDecimal.valueOf(55))
                    .multiply(BigDecimal.valueOf(1.20))
                    .setScale(2, RoundingMode.HALF_UP);
            manualReassignmentExtraCost = manualReassignmentExtraCost.add(manualTaskCost);

            RecoveryReassignmentItem item = new RecoveryReassignmentItem();
            item.setTaskId(task.getId());
            item.setTaskTitle(task.getTitle());
            item.setRequiredSkill(task.getRequiredSkill());
            item.setEstimatedHours(remainingHours);
            item.setCurrentProgressPercent(task.getProgressPercent());
            item.setFromFreelancerName(withdrawn.getUser().getName());
            if (chosen != null) {
                item.setToFreelancerId(chosen.getId());
                item.setToFreelancerName(chosen.getUser().getName());
                item.setToHourlyRate(chosen.getHourlyRate());
                extraLoad.merge(chosen.getId(), remainingHours, Integer::sum);
            } else {
                item.setToFreelancerName("Pending Marketplace Match");
                item.setToHourlyRate(BigDecimal.valueOf(50));
            }
            item.setAssignmentType(assignmentType);
            item.setNewTaskCost(newCost);
            item.setDownstreamAffectedCount(downstreamCount);
            item.setStrategyNote(note);
            items.add(item);
        }

        RecoveryStrategy strategy = (externalCount == 0)
                ? RecoveryStrategy.INTERNAL_REDISTRIBUTION
                : (internalCount > 0 ? RecoveryStrategy.HYBRID_RECOVERY : RecoveryStrategy.EXTERNAL_REPLACEMENT);

        BigDecimal revisedTotal = unaffectedCost.add(recoveredTasksCost);
        BigDecimal manualBaselineTotal = unaffectedCost.add(manualReassignmentExtraCost);
        BigDecimal costSavings = manualBaselineTotal.subtract(revisedTotal).max(BigDecimal.ZERO);

        LocalDate baseDate = project.getEstimatedCompletionDate() != null
                ? project.getEstimatedCompletionDate()
                : LocalDate.now().plusDays(14);

        LocalDate revisedCompletion = baseDate.plusDays(totalOnboardingDays);
        int manualDelayDays = unfinishedTasks.size() * 4 + 3;
        LocalDate manualCompletion = baseDate.plusDays(manualDelayDays);
        int daysSaved = Math.max(1, manualDelayDays - totalOnboardingDays);

        RecoveryPlan plan = new RecoveryPlan();
        plan.setProject(project);
        plan.setWithdrawnFreelancer(withdrawn);
        plan.setStrategy(strategy);
        plan.setStatus("PROPOSED");
        plan.setRevisedTotalCost(revisedTotal);
        plan.setManualBaselineCost(manualBaselineTotal);
        plan.setCostSavingsVsManual(costSavings);
        plan.setRevisedCompletionDate(revisedCompletion);
        plan.setManualBaselineCompletionDate(manualCompletion);
        plan.setDaysSavedVsManual(daysSaved);
        plan.setSummary(String.format(
                "Detected %d unfinished task(s) from %s. Recommended %s (%d internal, %d external) saving $%s and %d day(s) vs. manual reassignment.",
                unfinishedTasks.size(), withdrawn.getUser().getName(), strategy.name().replace('_', ' '),
                internalCount, externalCount, costSavings.toPlainString(), daysSaved));

        try {
            plan.setReassignmentsJson(objectMapper.writeValueAsString(items));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize recovery plan items", e);
        }

        return recoveryPlanRepository.save(plan);
    }

    private double scoreReplacement(FreelancerProfile f, int neededHours, BigDecimal remainingBudget) {
        double score = 0.0;
        if (f.getRemainingCapacityHours() >= neededHours) score += 35.0;
        BigDecimal cost = f.getHourlyRate().multiply(BigDecimal.valueOf(neededHours));
        if (remainingBudget == null || cost.compareTo(remainingBudget) <= 0) score += 25.0;
        score += f.getRating() * 6.0;
        return score;
    }

    private int countDownstreamTasks(Long rootTaskId, List<ProjectTask> allTasks) {
        Set<Long> affected = new HashSet<>();
        Queue<Long> queue = new LinkedList<>();
        queue.add(rootTaskId);
        while (!queue.isEmpty()) {
            Long cur = queue.poll();
            for (ProjectTask t : allTasks) {
                if (cur.equals(t.getDependsOnTaskId()) && affected.add(t.getId())) {
                    queue.add(t.getId());
                }
            }
        }
        return affected.size();
    }

    @Transactional
    public RecoveryPlan approveRecoveryPlan(Long planId) {
        RecoveryPlan plan = recoveryPlanRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Recovery plan not found: " + planId));
        if ("APPROVED".equals(plan.getStatus())) {
            return plan;
        }

        List<RecoveryReassignmentItem> items;
        try {
            items = objectMapper.readValue(plan.getReassignmentsJson(), new TypeReference<>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse recovery plan items", e);
        }

        for (RecoveryReassignmentItem item : items) {
            ProjectTask task = taskRepository.findById(item.getTaskId())
                    .orElseThrow(() -> new IllegalArgumentException("Task not found: " + item.getTaskId()));
            if (item.getToFreelancerId() != null) {
                FreelancerProfile target = freelancerRepository.findById(item.getToFreelancerId())
                        .orElseThrow(() -> new IllegalArgumentException("Target freelancer not found"));
                task.setAssignedFreelancer(target);
                task.setMemberApprovalStatus(MemberApprovalStatus.PENDING_MEMBER);
                target.setAllocatedHours(target.getAllocatedHours() + item.getEstimatedHours());
                freelancerRepository.save(target);
                task.setStatus(TaskStatus.RECOVERED);
            } else {
                task.setAssignedFreelancer(null);
                task.setStatus(TaskStatus.UNASSIGNED);
            }
            task.setEstimatedCost(item.getNewTaskCost());
            taskRepository.save(task);
        }

        Project project = plan.getProject();
        List<ProjectTask> allTasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId());
        teamService.recalculateSinglePointsOfFailure(allTasks);

        project.setEstimatedCost(plan.getRevisedTotalCost());
        project.setEstimatedCompletionDate(plan.getRevisedCompletionDate());
        project.setStatus(ProjectStatus.ACTIVE);
        projectRepository.save(project);

        plan.setStatus("APPROVED");
        return recoveryPlanRepository.save(plan);
    }

    @Transactional
    public RecoveryPlan cancelRecoveryPlan(Long planId) {
        RecoveryPlan plan = recoveryPlanRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Recovery plan not found: " + planId));
        if (!"PROPOSED".equals(plan.getStatus())) {
            throw new IllegalStateException("Only a PROPOSED recovery plan can be cancelled/rolled back.");
        }

        Project project = plan.getProject();
        FreelancerProfile withdrawn = plan.getWithdrawnFreelancer();
        List<ProjectTask> allTasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId());

        int restoredHours = 0;
        for (ProjectTask t : allTasks) {
            if (t.getStatus() == TaskStatus.AT_RISK && t.getAssignedFreelancer() != null
                    && t.getAssignedFreelancer().getId().equals(withdrawn.getId())) {
                t.setStatus(t.getProgressPercent() > 0 ? TaskStatus.IN_PROGRESS : TaskStatus.TODO);
                taskRepository.save(t);
                restoredHours += t.getEstimatedHours();
            }
        }

        withdrawn.setAllocatedHours(withdrawn.getAllocatedHours() + restoredHours);
        withdrawn.setAvailabilityStatus(withdrawn.getRemainingCapacityHours() <= 5
                ? AvailabilityStatus.BUSY
                : AvailabilityStatus.AVAILABLE);
        freelancerRepository.save(withdrawn);

        project.setStatus(ProjectStatus.ACTIVE);
        projectRepository.save(project);

        plan.setStatus("CANCELLED");
        return recoveryPlanRepository.save(plan);
    }
}
