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
        // Idempotently ensure core accounts & a large pool of backup employees exist even on existing MySQL DBs
        UserAccount client1 = ensureUser("Aarav Mehta (FinTech Client)", "client@crewova.io", "demo123", UserRole.CLIENT);
        ensureUser("Apex Tech Organization", "org@crewova.io", "demo123", UserRole.ORGANIZATION);
        ensureUser("Elena Vance (Retail Client)", "elena@crewova.io", "demo123", UserRole.CLIENT);

        // Large pool of 16 Freelancers across all skills & tiers so recovery always finds a match
        ensureFreelancer("Maya Lin", "maya@crewova.io", "Senior UI/UX & Frontend Architect",
                ExperienceLevel.EXPERT, 6, 55, 6200, 2200, PaymentModel.PER_MONTH, 35, 4.9, 28, Set.of("UI/UX Design", "React", "HTML/CSS"));
        ensureFreelancer("Rohan Verma", "rohan@crewova.io", "Spring Boot & MySQL Backend Engineer",
                ExperienceLevel.EXPERT, 5, 60, 6800, 2500, PaymentModel.PER_TASK_FIXED, 40, 4.8, 22, Set.of("Java", "Spring Boot", "MySQL", "REST API"));
        ensureFreelancer("Sofia Patel", "sofia@crewova.io", "Full-Stack Java & React Developer",
                ExperienceLevel.INTERMEDIATE, 3, 42, 4600, 1750, PaymentModel.PER_PROJECT_DEADLINE, 35, 4.7, 14, Set.of("Java", "Spring Boot", "React", "MySQL"));
        ensureFreelancer("Liam O'Connor", "liam@crewova.io", "Junior Frontend & QA Specialist",
                ExperienceLevel.BEGINNER, 1, 22, 2400, 900, PaymentModel.PER_TASK_FIXED, 30, 4.6, 3, Set.of("HTML/CSS", "QA Testing", "React"));
        ensureFreelancer("Nadia Kim", "nadia@crewova.io", "Junior Data & Python Analyst",
                ExperienceLevel.BEGINNER, 1, 24, 2600, 950, PaymentModel.HOURLY, 30, 4.5, 2, Set.of("Python", "MySQL", "QA Testing"));
        ensureFreelancer("Carlos Mendez", "carlos@crewova.io", "Cloud DevOps & API Integrator",
                ExperienceLevel.INTERMEDIATE, 4, 48, 5200, 1900, PaymentModel.PER_MONTH, 30, 4.8, 16, Set.of("DevOps", "Spring Boot", "REST API"));
        ensureFreelancer("Zara Ahmed", "zara@crewova.io", "Product Designer & Prototyping Lead",
                ExperienceLevel.INTERMEDIATE, 3, 40, 4300, 1600, PaymentModel.PER_PROJECT_DEADLINE, 25, 4.7, 11, Set.of("UI/UX Design", "HTML/CSS"));

        // Additional backup employees for guaranteed recovery across every skill
        ensureFreelancer("Ethan Brooks", "ethan@crewova.io", "Senior Spring Boot & Microservices Engineer",
                ExperienceLevel.EXPERT, 6, 58, 6400, 2300, PaymentModel.PER_TASK_FIXED, 40, 4.9, 19, Set.of("Java", "Spring Boot", "REST API", "MySQL"));
        ensureFreelancer("Priya Nair", "priya@crewova.io", "React & TypeScript Frontend Engineer",
                ExperienceLevel.INTERMEDIATE, 3, 44, 4800, 1800, PaymentModel.PER_MONTH, 35, 4.8, 12, Set.of("React", "HTML/CSS", "UI/UX Design"));
        ensureFreelancer("Lucas Silva", "lucas@crewova.io", "MySQL DBA & Backend Developer",
                ExperienceLevel.INTERMEDIATE, 4, 46, 5000, 1850, PaymentModel.PER_TASK_FIXED, 35, 4.7, 15, Set.of("MySQL", "Java", "Spring Boot"));
        ensureFreelancer("Chloe Bennett", "chloe@crewova.io", "UI/UX Researcher & Visual Designer",
                ExperienceLevel.EXPERT, 5, 52, 5700, 2100, PaymentModel.PER_PROJECT_DEADLINE, 30, 4.9, 21, Set.of("UI/UX Design", "React", "HTML/CSS"));
        ensureFreelancer("Arjun Rao", "arjun@crewova.io", "QA Automation & Release Engineer",
                ExperienceLevel.INTERMEDIATE, 3, 34, 3800, 1400, PaymentModel.PER_TASK_FIXED, 35, 4.7, 10, Set.of("QA Testing", "Java", "REST API"));
        ensureFreelancer("Hannah Park", "hannah@crewova.io", "Junior React & QA Associate",
                ExperienceLevel.BEGINNER, 1, 23, 2500, 920, PaymentModel.HOURLY, 30, 4.6, 4, Set.of("React", "HTML/CSS", "QA Testing"));
        ensureFreelancer("Omar Hassan", "omar@crewova.io", "DevOps, Docker & Python Engineer",
                ExperienceLevel.EXPERT, 5, 56, 6100, 2250, PaymentModel.PER_MONTH, 35, 4.8, 17, Set.of("DevOps", "Python", "MySQL", "REST API"));
        ensureFreelancer("Elena Rostova", "rostova@crewova.io", "Junior Backend & SQL Developer",
                ExperienceLevel.BEGINNER, 1, 25, 2700, 1000, PaymentModel.PER_TASK_FIXED, 30, 4.5, 3, Set.of("Java", "Spring Boot", "MySQL"));
        ensureFreelancer("Daniel Cho", "daniel@crewova.io", "Full-Stack Python & React Engineer",
                ExperienceLevel.INTERMEDIATE, 4, 45, 4900, 1800, PaymentModel.PER_PROJECT_DEADLINE, 35, 4.8, 13, Set.of("Python", "React", "MySQL", "UI/UX Design"));

        if (templateRepo.count() > 0) return;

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

    private UserAccount ensureUser(String name, String email, String pass, UserRole role) {
        return userRepo.findByEmailIgnoreCase(email)
                .orElseGet(() -> userRepo.save(new UserAccount(name, email, pass, role)));
    }

    private void ensureFreelancer(String name, String email, String headline,
                                  ExperienceLevel level, int years, double hourlyRate,
                                  double monthlyRate, double projectRate, PaymentModel preferredModel,
                                  int capacity, double rating, int completed, Set<String> skills) {
        if (userRepo.findByEmailIgnoreCase(email).isPresent()) return;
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
        freelancerRepo.save(fp);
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
