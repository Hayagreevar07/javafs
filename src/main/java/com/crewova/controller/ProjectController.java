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
import java.util.*;

@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectRepository projectRepository;
    private final ProjectTaskRepository taskRepository;
    private final RecoveryPlanRepository recoveryPlanRepository;
    private final FreelancerProfileRepository freelancerRepository;
    private final TeamRecommendationService teamService;
    private final ProjectRecoveryService recoveryService;

    public ProjectController(ProjectRepository projectRepository,
                             ProjectTaskRepository taskRepository,
                             RecoveryPlanRepository recoveryPlanRepository,
                             FreelancerProfileRepository freelancerRepository,
                             TeamRecommendationService teamService,
                             ProjectRecoveryService recoveryService) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.recoveryPlanRepository = recoveryPlanRepository;
        this.freelancerRepository = freelancerRepository;
        this.teamService = teamService;
        this.recoveryService = recoveryService;
    }

    @GetMapping
    public List<Project> listAll() {
        return projectRepository.findAllByOrderByCreatedAtDesc();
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
    public ResponseEntity<ProjectDetailResponse> createProject(@RequestBody CreateProjectRequest req) {
        Project project = teamService.createProjectWithRecommendedTeam(req);
        return getProjectDetail(project.getId());
    }

    @PostMapping("/{id}/approve-team")
    public ResponseEntity<ProjectDetailResponse> approveTeam(@PathVariable Long id) {
        teamService.approveTeam(id);
        return getProjectDetail(id);
    }

    @PutMapping("/tasks/{taskId}/reassign/{freelancerId}")
    public ResponseEntity<ProjectDetailResponse> reassignTask(@PathVariable Long taskId, @PathVariable Long freelancerId) {
        ProjectTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        FreelancerProfile fp = freelancerRepository.findById(freelancerId)
                .orElseThrow(() -> new IllegalArgumentException("Freelancer not found"));
        Project project = task.getProject();
        List<ProjectTask> allTasks = taskRepository.findByProjectIdOrderByOrderIndexAsc(project.getId());
        double totalCapWeight = Math.max(1.0, allTasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());
        task.setAssignedFreelancer(fp);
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
    public ResponseEntity<ProjectTask> approveTask(@PathVariable Long taskId, @RequestBody(required = false) Map<String, Object> body) {
        return taskRepository.findById(taskId).map(task -> {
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
    public ResponseEntity<RecoveryPlan> approveRecoveryPlan(@PathVariable Long planId) {
        return ResponseEntity.ok(recoveryService.approveRecoveryPlan(planId));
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
