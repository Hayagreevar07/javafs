package com.crewova.controller;

import com.crewova.model.*;
import com.crewova.repository.*;
import com.crewova.service.TeamRecommendationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/applications")
@CrossOrigin(origins = "*")
public class ProjectApplicationController {

    private final ProjectApplicationRepository appRepo;
    private final ProjectRepository projectRepo;
    private final ProjectTaskRepository taskRepo;
    private final FreelancerProfileRepository freelancerRepo;
    private final UserAccountRepository userRepo;
    private final TeamRecommendationService teamService;

    public ProjectApplicationController(ProjectApplicationRepository appRepo,
                                        ProjectRepository projectRepo,
                                        ProjectTaskRepository taskRepo,
                                        FreelancerProfileRepository freelancerRepo,
                                        UserAccountRepository userRepo,
                                        TeamRecommendationService teamService) {
        this.appRepo = appRepo;
        this.projectRepo = projectRepo;
        this.taskRepo = taskRepo;
        this.freelancerRepo = freelancerRepo;
        this.userRepo = userRepo;
        this.teamService = teamService;
    }

    private boolean isClientOrOrg(Long actorUserId) {
        if (actorUserId == null) return true;
        return userRepo.findById(actorUserId)
                .map(u -> u.getRole() == UserRole.CLIENT || u.getRole() == UserRole.ORGANIZATION)
                .orElse(false);
    }

    @PostMapping("/project/{projectId}")
    public ResponseEntity<?> applyToProject(@PathVariable Long projectId,
                                            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
                                            @RequestBody Map<String, Object> body) {
        Long userId = headerUserId != null
                ? headerUserId
                : (body.get("userId") != null ? Long.valueOf(body.get("userId").toString()) : null);
        FreelancerProfile applicant = null;
        if (body.get("freelancerId") != null) {
            applicant = freelancerRepo.findById(Long.valueOf(body.get("freelancerId").toString())).orElse(null);
        } else if (userId != null) {
            applicant = freelancerRepo.findByUserId(userId).orElse(null);
        }
        if (applicant == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Employee/Freelancer profile not found."));
        }
        if (appRepo.existsByProjectIdAndApplicantIdAndStatus(projectId, applicant.getId(), ApplicationStatus.PENDING)) {
            return ResponseEntity.badRequest().body(Map.of("error", "You already have a pending request for this project."));
        }

        Project project = projectRepo.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));

        ProjectApplication app = new ProjectApplication();
        app.setProject(project);
        app.setApplicant(applicant);
        app.setCoverNote((String) body.getOrDefault("coverNote", "Interested in collaborating on this project."));
        if (body.get("proposedRate") != null && !body.get("proposedRate").toString().isBlank()) {
            app.setProposedRate(new BigDecimal(body.get("proposedRate").toString()));
        } else {
            app.setProposedRate(applicant.getHourlyRate());
        }
        if (body.get("taskId") != null && !body.get("taskId").toString().isBlank()) {
            Long taskId = Long.valueOf(body.get("taskId").toString());
            taskRepo.findById(taskId).ifPresent(app::setTask);
        }
        app.setStatus(ApplicationStatus.PENDING);
        return ResponseEntity.ok(appRepo.save(app));
    }

    @GetMapping("/project/{projectId}")
    public List<ProjectApplication> listByProject(@PathVariable Long projectId) {
        return appRepo.findByProjectIdOrderByAppliedAtDesc(projectId);
    }

    @GetMapping("/my/{freelancerId}")
    public List<ProjectApplication> listMyApplications(@PathVariable Long freelancerId) {
        return appRepo.findByApplicantIdOrderByAppliedAtDesc(freelancerId);
    }

    @PostMapping("/{appId}/accept")
    public ResponseEntity<?> acceptApplication(@PathVariable Long appId,
                                               @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
                                               @RequestBody(required = false) Map<String, Object> body) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Company/Client accounts can accept applications."));
        }
        return appRepo.findById(appId).map(app -> {
            Project project = app.getProject();
            FreelancerProfile applicant = app.getApplicant();
            ProjectTask targetTask = app.getTask();

            if (body != null && body.get("taskId") != null && !body.get("taskId").toString().isBlank()) {
                Long tid = Long.valueOf(body.get("taskId").toString());
                targetTask = taskRepo.findById(tid).orElse(targetTask);
            }
            List<ProjectTask> allTasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(project.getId());
            if (targetTask == null && !allTasks.isEmpty()) {
                targetTask = allTasks.stream()
                        .filter(t -> t.getAssignedFreelancer() == null || applicant.hasSkill(t.getRequiredSkill()))
                        .findFirst()
                        .orElse(allTasks.get(0));
            }
            if (targetTask != null) {
                FreelancerProfile prev = targetTask.getAssignedFreelancer();
                if (prev != null && !prev.getId().equals(applicant.getId()) && targetTask.getStatus() != TaskStatus.UNASSIGNED && targetTask.getStatus() != TaskStatus.APPROVED) {
                    prev.setAllocatedHours(Math.max(0, prev.getAllocatedHours() - targetTask.getEstimatedHours()));
                    freelancerRepo.save(prev);
                }
                if (project.getStatus() == ProjectStatus.ACTIVE && (prev == null || !prev.getId().equals(applicant.getId()))) {
                    applicant.setAllocatedHours(applicant.getAllocatedHours() + targetTask.getEstimatedHours());
                    freelancerRepo.save(applicant);
                }
                targetTask.setAssignedFreelancer(applicant);
                targetTask.setMemberApprovalStatus(MemberApprovalStatus.ACCEPTED);
                if (project.getStatus() == ProjectStatus.ACTIVE && targetTask.getStatus() == TaskStatus.UNASSIGNED) {
                    targetTask.setStatus(TaskStatus.TODO);
                }
                double totalCapWeight = Math.max(1.0, allTasks.stream().mapToDouble(t -> t.getCapacitySize().getWeight()).sum());
                targetTask.setEstimatedCost(teamService.calculateTaskCost(project, targetTask, applicant, totalCapWeight, 1.0));
                taskRepo.save(targetTask);

                allTasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(project.getId());
                teamService.recalculateSinglePointsOfFailure(allTasks);
                BigDecimal totalCost = allTasks.stream()
                        .map(t -> t.getEstimatedCost() != null ? t.getEstimatedCost() : BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                project.setEstimatedCost(totalCost);
                projectRepositorySave(project);
                app.setTask(targetTask);
            }

            app.setStatus(ApplicationStatus.ACCEPTED);
            if (body != null && body.containsKey("companyNote")) {
                app.setCompanyNote((String) body.get("companyNote"));
            } else {
                app.setCompanyNote("Application accepted and assigned to project.");
            }
            return ResponseEntity.ok(appRepo.save(app));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{appId}/reject")
    public ResponseEntity<?> rejectApplication(@PathVariable Long appId,
                                               @RequestHeader(value = "X-User-Id", required = false) Long actorUserId,
                                               @RequestBody(required = false) Map<String, Object> body) {
        if (!isClientOrOrg(actorUserId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied: Only Company/Client accounts can reject applications."));
        }
        return appRepo.findById(appId).map(app -> {
            app.setStatus(ApplicationStatus.REJECTED);
            if (body != null && body.containsKey("companyNote")) {
                app.setCompanyNote((String) body.get("companyNote"));
            } else {
                app.setCompanyNote("Position filled by another team member.");
            }
            return ResponseEntity.ok(appRepo.save(app));
        }).orElse(ResponseEntity.notFound().build());
    }

    private void projectRepositorySave(Project p) {
        projectRepo.save(p);
    }
}
