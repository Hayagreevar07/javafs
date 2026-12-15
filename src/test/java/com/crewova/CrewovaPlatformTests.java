package com.crewova;

import com.crewova.dto.CreateProjectRequest;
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
        assertEquals(TaskStatus.RECOVERED, recoveredTask.getStatus());
        assertNotEquals(withdrawnId, recoveredTask.getAssignedFreelancer().getId());
    }

    @Test
    void testFlexiblePaymentModelsAndTaskSizing() {
        UserAccount client = userRepo.findByEmailIgnoreCase("client@crewova.io").orElseThrow();
        ProjectTemplate tpl = templateRepo.findAll().get(0);

        for (PaymentModel model : List.of(PaymentModel.PER_TASK_FIXED, PaymentModel.PER_MONTH, PaymentModel.PER_PROJECT_DEADLINE)) {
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
}
