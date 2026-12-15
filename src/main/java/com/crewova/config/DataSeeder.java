package com.crewova.config;

import com.crewova.dto.CreateProjectRequest;
import com.crewova.model.*;
import com.crewova.repository.*;
import com.crewova.service.TeamRecommendationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserAccountRepository userRepo;
    private final FreelancerProfileRepository freelancerRepo;
    private final ProjectTemplateRepository templateRepo;
    private final TeamRecommendationService teamService;
    private final ProjectTaskRepository taskRepo;

    public DataSeeder(UserAccountRepository userRepo,
                      FreelancerProfileRepository freelancerRepo,
                      ProjectTemplateRepository templateRepo,
                      TeamRecommendationService teamService,
                      ProjectTaskRepository taskRepo) {
        this.userRepo = userRepo;
        this.freelancerRepo = freelancerRepo;
        this.templateRepo = templateRepo;
        this.teamService = teamService;
        this.taskRepo = taskRepo;
    }

    @Override
    public void run(String... args) {
        if (userRepo.count() > 0) return;

        // Clients
        UserAccount client1 = userRepo.save(new UserAccount("Aarav Mehta (FinTech Client)", "client@crewova.io", "demo123", UserRole.CLIENT));
        userRepo.save(new UserAccount("Elena Vance (Retail Client)", "elena@crewova.io", "demo123", UserRole.CLIENT));

        // Freelancers (Mix of Expert, Intermediate, and Beginner with Hourly, Monthly & Project rates)
        createFreelancer("Maya Lin", "maya@crewova.io", "Senior UI/UX & Frontend Architect",
                ExperienceLevel.EXPERT, 6, 55, 6200, 2200, PaymentModel.PER_MONTH, 35, 4.9, 28, Set.of("UI/UX Design", "React", "HTML/CSS"));
        createFreelancer("Rohan Verma", "rohan@crewova.io", "Spring Boot & MySQL Backend Engineer",
                ExperienceLevel.EXPERT, 5, 60, 6800, 2500, PaymentModel.PER_TASK_FIXED, 40, 4.8, 22, Set.of("Java", "Spring Boot", "MySQL", "REST API"));
        createFreelancer("Sofia Patel", "sofia@crewova.io", "Full-Stack Java & React Developer",
                ExperienceLevel.INTERMEDIATE, 3, 42, 4600, 1750, PaymentModel.PER_PROJECT_DEADLINE, 35, 4.7, 14, Set.of("Java", "Spring Boot", "React", "MySQL"));
        createFreelancer("Liam O'Connor", "liam@crewova.io", "Junior Frontend & QA Specialist",
                ExperienceLevel.BEGINNER, 1, 22, 2400, 900, PaymentModel.PER_TASK_FIXED, 30, 4.6, 3, Set.of("HTML/CSS", "QA Testing", "React"));
        createFreelancer("Nadia Kim", "nadia@crewova.io", "Junior Data & Python Analyst",
                ExperienceLevel.BEGINNER, 1, 24, 2600, 950, PaymentModel.HOURLY, 30, 4.5, 2, Set.of("Python", "MySQL", "QA Testing"));
        createFreelancer("Carlos Mendez", "carlos@crewova.io", "Cloud DevOps & API Integrator",
                ExperienceLevel.INTERMEDIATE, 4, 48, 5200, 1900, PaymentModel.PER_MONTH, 30, 4.8, 16, Set.of("DevOps", "Spring Boot", "REST API"));
        createFreelancer("Zara Ahmed", "zara@crewova.io", "Product Designer & Prototyping Lead",
                ExperienceLevel.INTERMEDIATE, 3, 40, 4300, 1600, PaymentModel.PER_PROJECT_DEADLINE, 25, 4.7, 11, Set.of("UI/UX Design", "HTML/CSS"));

        // Predefined Project Templates with Task Dependencies
        ProjectTemplate saasTemplate = createTemplate(
                "Full-Stack SaaS MVP",
                "SaaS Products",
                "End-to-end SaaS web app with UI/UX design, MySQL schema, Spring Boot API, frontend, and QA.",
                21,
                List.of(
                        tplTask("UI/UX Wireframes & Design System", "Create responsive Figma/HTML prototypes.", "UI/UX Design", 16, TaskLevel.MEDIUM, TaskCapacitySize.MEDIUM, false, 1, null),
                        tplTask("MySQL Database Schema & Models", "Design normalized relational tables & indexes.", "MySQL", 14, TaskLevel.HIGH, TaskCapacitySize.SMALL, false, 2, null),
                        tplTask("Spring Boot REST API & Business Logic", "Implement core endpoints and services.", "Spring Boot", 28, TaskLevel.CRITICAL, TaskCapacitySize.LARGE, false, 3, 2),
                        tplTask("Frontend Dashboard Integration", "Build interactive HTML/CSS/JS views.", "React", 24, TaskLevel.HIGH, TaskCapacitySize.LARGE, false, 4, 1),
                        tplTask("End-to-End QA & Test Suite", "Write test cases and verify user flows.", "QA Testing", 14, TaskLevel.LOW, TaskCapacitySize.SMALL, true, 5, 3)
                )
        );

        createTemplate(
                "E-Commerce Storefront",
                "Web Commerce",
                "Scalable storefront with catalog, cart, checkout API, and automated QA.",
                18,
                List.of(
                        tplTask("Storefront UI & Product Grid", "Responsive product listing and cart UI.", "HTML/CSS", 16, TaskLevel.LOW, TaskCapacitySize.MEDIUM, true, 1, null),
                        tplTask("Catalog & Order Database", "MySQL schema for inventory and orders.", "MySQL", 14, TaskLevel.MEDIUM, TaskCapacitySize.SMALL, false, 2, null),
                        tplTask("Checkout & Payment API", "Spring Boot order processing endpoints.", "Spring Boot", 24, TaskLevel.CRITICAL, TaskCapacitySize.LARGE, false, 3, 2),
                        tplTask("Checkout QA & Load Verification", "Verify cart edge cases and order flow.", "QA Testing", 12, TaskLevel.LOW, TaskCapacitySize.SMALL, true, 4, 3)
                )
        );

        createTemplate(
                "Analytics & Reporting Portal",
                "Data & BI",
                "Interactive analytics portal with Python data pipeline, SQL warehouse, and dashboard.",
                15,
                List.of(
                        tplTask("Data Ingestion & Cleaning Script", "Python ETL script for metrics.", "Python", 18, TaskLevel.LOW, TaskCapacitySize.MEDIUM, true, 1, null),
                        tplTask("Analytics Warehouse Schema", "MySQL aggregation tables & views.", "MySQL", 14, TaskLevel.MEDIUM, TaskCapacitySize.SMALL, false, 2, 1),
                        tplTask("Visualization Dashboard UI", "Interactive charts and KPI cards.", "UI/UX Design", 18, TaskLevel.HIGH, TaskCapacitySize.MEDIUM, false, 3, 2),
                        tplTask("Dashboard QA & Data Audit", "Cross-check metrics against raw data.", "QA Testing", 10, TaskLevel.LOW, TaskCapacitySize.SMALL, true, 4, 3)
                )
        );

        // Seed 1 active sample project so the user can immediately test Task Progress & Project Recovery!
        CreateProjectRequest sampleReq = new CreateProjectRequest();
        sampleReq.setClientId(client1.getId());
        sampleReq.setTitle("FinTech Expense & Team Tracker");
        sampleReq.setDescription("Collaborative expense approval SaaS with automated team analytics and MySQL persistence.");
        sampleReq.setTemplateId(saasTemplate.getId());
        sampleReq.setBudget(new BigDecimal("5200"));
        sampleReq.setDeadline(LocalDate.now().plusDays(24));
        sampleReq.setPaymentModel("PER_TASK_FIXED");

        Project seeded = teamService.createProjectWithRecommendedTeam(sampleReq);
        teamService.approveTeam(seeded.getId());

        // Advance first 2 tasks slightly to make the demo realistic
        List<ProjectTask> seededTasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(seeded.getId());
        if (seededTasks.size() >= 2) {
            seededTasks.get(0).setProgressPercent(100);
            seededTasks.get(0).setStatus(TaskStatus.APPROVED);
            seededTasks.get(0).setDeliverableNotes("Approved design tokens and responsive wireframes.");
            seededTasks.get(0).setClientRating(5);
            taskRepo.save(seededTasks.get(0));

            seededTasks.get(1).setProgressPercent(65);
            seededTasks.get(1).setStatus(TaskStatus.IN_PROGRESS);
            seededTasks.get(1).setDeliverableNotes("Core schema migrated; working on composite indexes.");
            taskRepo.save(seededTasks.get(1));
        }
    }

    private FreelancerProfile createFreelancer(String name, String email, String headline,
                                             ExperienceLevel level, int years, double hourlyRate,
                                             double monthlyRate, double projectRate, PaymentModel preferredModel,
                                             int capacity, double rating, int completed, Set<String> skills) {
        UserAccount u = userRepo.save(new UserAccount(name, email, "demo123", UserRole.FREELANCER));
        FreelancerProfile fp = new FreelancerProfile();
        fp.setUser(u);
        fp.setHeadline(headline);
        fp.setExperienceLevel(level);
        fp.setYearsExperience(years);
        fp.setHourlyRate(BigDecimal.valueOf(hourlyRate));
        fp.setMonthlyRate(BigDecimal.valueOf(monthlyRate));
        fp.setProjectRate(BigDecimal.valueOf(projectRate));
        fp.setPreferredBillingModel(preferredModel);
        fp.setWeeklyCapacityHours(capacity);
        fp.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
        fp.setRating(rating);
        fp.setCompletedTasksCount(completed);
        fp.setSkills(skills);
        return freelancerRepo.save(fp);
    }

    private ProjectTemplate createTemplate(String name, String category, String desc, int days, List<TemplateTask> tasks) {
        ProjectTemplate pt = new ProjectTemplate();
        pt.setName(name);
        pt.setCategory(category);
        pt.setDescription(desc);
        pt.setDefaultDurationDays(days);
        for (TemplateTask t : tasks) {
            t.setTemplate(pt);
        }
        pt.setTasks(tasks);
        return templateRepo.save(pt);
    }

    private TemplateTask tplTask(String title, String desc, String skill, int hours,
                                 TaskLevel level, TaskCapacitySize size,
                                 boolean beginnerFriendly, int order, Integer dependsOn) {
        TemplateTask tt = new TemplateTask();
        tt.setTitle(title);
        tt.setDescription(desc);
        tt.setRequiredSkill(skill);
        tt.setEstimatedHours(hours);
        tt.setTaskLevel(level);
        tt.setCapacitySize(size);
        tt.setBeginnerFriendly(beginnerFriendly);
        tt.setOrderIndex(order);
        tt.setDependsOnOrderIndex(dependsOn);
        return tt;
    }
}
