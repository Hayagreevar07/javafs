package com.crewova;

import com.crewova.controller.AuthController;
import com.crewova.controller.ChatController;
import com.crewova.controller.FreelancerController;
import com.crewova.controller.ProjectApplicationController;
import com.crewova.controller.ProjectController;
import com.crewova.dto.CreateProjectRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.crewova.model.*;
import com.crewova.repository.*;
import com.crewova.service.ProjectRecoveryService;
import com.crewova.service.TeamRecommendationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("h2")
class CrewovaPlatformTests {

    @Autowired
    private TeamRecommendationService teamService;
    @Autowired
    private ProjectRecoveryService recoveryService;
    @Autowired
    private ProjectRepository projectRepo;
    @Autowired
    private ProjectTaskRepository taskRepo;
    @Autowired
    private ProjectTemplateRepository templateRepo;
    @Autowired
    private UserAccountRepository userRepo;
    @Autowired
    private FreelancerProfileRepository freelancerRepo;
    @Autowired
    private ProjectController projectController;
    @Autowired
    private FreelancerController freelancerController;
    @Autowired
    private AuthController authController;
    @Autowired
    private ChatController chatController;
    @Autowired
    private ProjectApplicationController appController;

    @Test
    void testSmartTeamFormationAndSpofDetection() {
        UserAccount client = userRepo.findByEmailIgnoreCase("client@crewova.io").orElseThrow();
        ProjectTemplate tpl = templateRepo.findAll().get(0);

        CreateProjectRequest req = new CreateProjectRequest();
        req.setClientId(client.getId());
        req.setTitle("Test SaaS Project");
        req.setDescription("Automated test project");
        req.setTemplateId(tpl.getId());
        req.setBudget(new BigDecimal("6000"));
        req.setDeadline(LocalDate.now().plusDays(21));

        Project project = teamService.createProjectWithRecommendedTeam(req);
        assertEquals(ProjectStatus.RECOMMENDED, project.getStatus());

        List<ProjectTask> tasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(project.getId());
        assertEquals(tpl.getTasks().size(), tasks.size());
        assertTrue(tasks.stream().allMatch(t -> t.getAssignedFreelancer() != null));
        assertTrue(tasks.stream().anyMatch(t -> t.getDependsOnTaskId() != null));

        Project active = teamService.approveTeam(project.getId());
        assertEquals(ProjectStatus.ACTIVE, active.getStatus());
    }

    @Test
    void testProjectRecoveryOnFreelancerWithdrawal() {
        Project project = projectRepo.findAll().stream()
                .filter(p -> p.getStatus() == ProjectStatus.ACTIVE)
                .findFirst()
                .orElseThrow();

        List<ProjectTask> tasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(project.getId());
        ProjectTask targetTask = tasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.APPROVED && t.getAssignedFreelancer() != null)
                .findFirst()
                .orElseThrow();

        Long withdrawnId = targetTask.getAssignedFreelancer().getId();
        RecoveryPlan plan = recoveryService.handleFreelancerWithdrawal(project.getId(), withdrawnId);

        assertEquals("PROPOSED", plan.getStatus());
        assertNotNull(plan.getRevisedTotalCost());
        assertNotNull(plan.getManualBaselineCost());
        assertTrue(plan.getDaysSavedVsManual() >= 1);

        RecoveryPlan approved = recoveryService.approveRecoveryPlan(plan.getId());
        assertEquals("APPROVED", approved.getStatus());

        Project updated = projectRepo.findById(project.getId()).orElseThrow();
        assertEquals(ProjectStatus.ACTIVE, updated.getStatus());

        ProjectTask recoveredTask = taskRepo.findById(targetTask.getId()).orElseThrow();
        assertTrue(recoveredTask.getStatus() == TaskStatus.RECOVERED
                || recoveredTask.getStatus() == TaskStatus.UNASSIGNED);
        assertTrue(recoveredTask.getAssignedFreelancer() == null
                || !withdrawnId.equals(recoveredTask.getAssignedFreelancer().getId()));
    }

    @Test
    void testFlexiblePaymentModelsAndTaskSizing() {
        UserAccount client = userRepo.findByEmailIgnoreCase("client@crewova.io").orElseThrow();
        ProjectTemplate tpl = templateRepo.findAll().get(0);

        for (PaymentModel model : List.of(PaymentModel.PER_TASK_FIXED, PaymentModel.PER_MONTH,
                PaymentModel.PER_PROJECT_DEADLINE)) {
            CreateProjectRequest req = new CreateProjectRequest();
            req.setClientId(client.getId());
            req.setTitle("Test " + model.name());
            req.setDescription("Testing " + model.name());
            req.setTemplateId(tpl.getId());
            req.setBudget(new BigDecimal("5000"));
            req.setDeadline(LocalDate.now().plusDays(14));
            req.setPaymentModel(model.name());

            Project p = teamService.createProjectWithRecommendedTeam(req);
            assertEquals(model, p.getPaymentModel());
            assertTrue(p.getEstimatedCost().compareTo(BigDecimal.ZERO) > 0);
        }
    }

    @Test
    void testOrganizationAccessLevelsAndProfileFreeBusyToggle() {
        UserAccount org = userRepo.findByEmailIgnoreCase("org@crewova.io").orElseThrow();
        assertEquals(UserRole.ORGANIZATION, org.getRole());

        UserAccount freelancerUser = userRepo.findByEmailIgnoreCase("maya@crewova.io").orElseThrow();
        FreelancerProfile fp = freelancerRepo.findByUserId(freelancerUser.getId()).orElseThrow();

        // Freelancer cannot approve a team (403 Forbidden)
        Project activeProj = projectRepo.findAll().get(0);
        ResponseEntity<?> denied = projectController.approveTeam(activeProj.getId(), freelancerUser.getId());
        assertEquals(HttpStatus.FORBIDDEN, denied.getStatusCode());

        // Freelancer can toggle Free / Busy in profile
        ResponseEntity<FreelancerProfile> busyRes = freelancerController.updateAvailability(fp.getId(),
                java.util.Map.of("availabilityStatus", "BUSY"));
        assertEquals(AvailabilityStatus.BUSY, busyRes.getBody().getAvailabilityStatus());

        ResponseEntity<FreelancerProfile> freeRes = freelancerController.updateAvailability(fp.getId(),
                java.util.Map.of("availabilityStatus", "FREE"));
        assertEquals(AvailabilityStatus.AVAILABLE, freeRes.getBody().getAvailabilityStatus());
    }

    @Test
    void testAutoTaskBreakdownCrudAndCancelWithdrawal() {
        UserAccount client = userRepo.findByEmailIgnoreCase("client@crewova.io").orElseThrow();
        CreateProjectRequest req = new CreateProjectRequest();
        req.setClientId(client.getId());
        req.setTitle("E-Commerce Analytics Portal");
        req.setDescription("Build an ecommerce storefront with MySQL database, Spring Boot API, and React dashboard.");
        req.setBudget(new BigDecimal("6500"));
        req.setDeadline(LocalDate.now().plusDays(20));
        req.setPaymentModel("PER_TASK_FIXED");

        // No templateId -> Smart Auto-Task Breakdown
        Project autoProj = teamService.createProjectWithRecommendedTeam(req);
        List<ProjectTask> autoTasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(autoProj.getId());
        assertTrue(autoTasks.size() >= 4);
        assertTrue(autoTasks.stream().anyMatch(t -> t.getDependsOnTaskId() != null));
        teamService.approveTeam(autoProj.getId());

        // Trigger withdrawal and then Undo / Cancel it
        Long flId = autoTasks.get(0).getAssignedFreelancer().getId();
        RecoveryPlan proposed = recoveryService.handleFreelancerWithdrawal(autoProj.getId(), flId);
        assertEquals("PROPOSED", proposed.getStatus());

        RecoveryPlan cancelled = recoveryService.cancelRecoveryPlan(proposed.getId());
        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals(ProjectStatus.ACTIVE, projectRepo.findById(autoProj.getId()).orElseThrow().getStatus());
        assertNotEquals(AvailabilityStatus.UNAVAILABLE,
                freelancerRepo.findById(flId).orElseThrow().getAvailabilityStatus());

        // Add Task & Delete Task CRUD
        projectController.addTask(autoProj.getId(), client.getId(), java.util.Map.of(
                "title", "Extra Audit Task",
                "requiredSkill", "QA Testing",
                "estimatedHours", 8,
                "taskLevel", "LOW",
                "capacitySize", "SMALL"));
        List<ProjectTask> afterAdd = taskRepo.findByProjectIdOrderByOrderIndexAsc(autoProj.getId());
        assertEquals(autoTasks.size() + 1, afterAdd.size());
        ProjectTask added = afterAdd.get(afterAdd.size() - 1);
        projectController.deleteTask(added.getId(), client.getId());
        assertEquals(autoTasks.size(), taskRepo.findByProjectIdOrderByOrderIndexAsc(autoProj.getId()).size());
    }

    @Test
    void testSeparateCompanyAndEmployeePortals() {
        // Employee cannot sign into COMPANY portal
        ResponseEntity<?> wrongPortal = authController.login(java.util.Map.of(
                "email", "maya@crewova.io",
                "password", "demo123",
                "portal", "COMPANY"));
        assertEquals(HttpStatus.FORBIDDEN, wrongPortal.getStatusCode());

        // Company can sign into COMPANY portal
        ResponseEntity<?> companyOk = authController.login(java.util.Map.of(
                "email", "org@crewova.io",
                "password", "demo123",
                "portal", "COMPANY"));
        assertEquals(HttpStatus.OK, companyOk.getStatusCode());

        // Employee can sign into EMPLOYEE portal and fetch their tasks
        ResponseEntity<?> empOk = authController.login(java.util.Map.of(
                "email", "maya@crewova.io",
                "password", "demo123",
                "portal", "EMPLOYEE"));
        assertEquals(HttpStatus.OK, empOk.getStatusCode());
    }

    @Test
    void testIndividualMemberApprovalAndTeamChat() {
        UserAccount org = userRepo.findByEmailIgnoreCase("org@crewova.io").orElseThrow();
        ProjectTemplate tpl = templateRepo.findAll().get(0);

        CreateProjectRequest req = new CreateProjectRequest();
        req.setClientId(org.getId());
        req.setTitle("Chat & Approval Test Project");
        req.setDescription("Testing individual member accept/decline and team chat.");
        req.setTemplateId(tpl.getId());
        req.setBudget(new BigDecimal("5000"));
        req.setDeadline(LocalDate.now().plusDays(20));

        Project p = teamService.createProjectWithRecommendedTeam(req);
        List<ProjectTask> tasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(p.getId());
        ProjectTask t1 = tasks.get(0);
        assertEquals(MemberApprovalStatus.PENDING_MEMBER, t1.getMemberApprovalStatus());

        // Member accepts task
        Long flUserId = t1.getAssignedFreelancer().getUser().getId();
        projectController.memberAcceptTask(t1.getId(), flUserId);
        assertEquals(MemberApprovalStatus.ACCEPTED, taskRepo.findById(t1.getId()).orElseThrow().getMemberApprovalStatus());

        // Another member declines task -> auto-reassigned
        ProjectTask t2 = tasks.get(1);
        Long origFlId = t2.getAssignedFreelancer().getId();
        Long origFlUserId = t2.getAssignedFreelancer().getUser().getId();
        projectController.memberDeclineTask(t2.getId(), origFlUserId);
        ProjectTask updatedT2 = taskRepo.findById(t2.getId()).orElseThrow();
        assertNotEquals(origFlId, updatedT2.getAssignedFreelancer().getId());
        assertEquals(MemberApprovalStatus.PENDING_MEMBER, updatedT2.getMemberApprovalStatus());

        // Team chat between Organization and Member
        chatController.sendMessage(p.getId(), org.getId(), java.util.Map.of("message", "Welcome to the team!"));
        chatController.sendMessage(p.getId(), flUserId, java.util.Map.of("message", "Excited to start!"));
        assertEquals(2, chatController.getMessages(p.getId()).size());
    }

    @Test
    void testInternshalaStyleProjectApplicationsAcceptAndReject() {
        UserAccount org = userRepo.findByEmailIgnoreCase("org@crewova.io").orElseThrow();
        UserAccount ethanUser = userRepo.findByEmailIgnoreCase("ethan@crewova.io").orElseThrow();
        UserAccount priyaUser = userRepo.findByEmailIgnoreCase("priya@crewova.io").orElseThrow();
        Project proj = projectRepo.findAll().get(0);
        List<ProjectTask> tasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(proj.getId());

        // Employee 1 applies & Company accepts
        ResponseEntity<?> res1 = appController.applyToProject(proj.getId(), ethanUser.getId(), java.util.Map.of(
                "coverNote", "5+ years Spring Boot experience",
                "taskId", tasks.get(0).getId()
        ));
        assertEquals(HttpStatus.OK, res1.getStatusCode());
        ProjectApplication app1 = (ProjectApplication) res1.getBody();
        assertEquals(ApplicationStatus.PENDING, app1.getStatus());

        ResponseEntity<?> accRes = appController.acceptApplication(app1.getId(), org.getId(), java.util.Map.of("companyNote", "Welcome aboard!"));
        assertEquals(HttpStatus.OK, accRes.getStatusCode());
        assertEquals(ApplicationStatus.ACCEPTED, ((ProjectApplication) accRes.getBody()).getStatus());

        // Employee 2 applies & Company rejects
        ResponseEntity<?> res2 = appController.applyToProject(proj.getId(), priyaUser.getId(), java.util.Map.of(
                "coverNote", "Frontend specialist"
        ));
        ProjectApplication app2 = (ProjectApplication) res2.getBody();
        ResponseEntity<?> rejRes = appController.rejectApplication(app2.getId(), org.getId(), java.util.Map.of("companyNote", "Role filled"));
        assertEquals(ApplicationStatus.REJECTED, ((ProjectApplication) rejRes.getBody()).getStatus());
    }

    @Test
    void testPartialScopeProjectOnlyCreatesRequestedParts() {
        UserAccount org = userRepo.findByEmailIgnoreCase("org@crewova.io").orElseThrow();
        CreateProjectRequest req = new CreateProjectRequest();
        req.setClientId(org.getId());
        req.setTitle("UI Redesign Only");
        req.setDescription("Only need UI wireframes, no backend or QA.");
        req.setRequiredSkills(List.of("UI/UX Design"));
        req.setBudget(new BigDecimal("1200"));
        req.setDeadline(LocalDate.now().plusDays(10));

        Project p = teamService.createProjectWithRecommendedTeam(req);
        List<ProjectTask> tasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(p.getId());
        assertEquals(1, tasks.size());
        assertEquals("UI/UX Design", tasks.get(0).getRequiredSkill());
    }
}
