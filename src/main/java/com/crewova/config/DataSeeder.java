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

        // 35 additional employees (51 total) across all skills, levels, and billing models
        String[][] extraTalent = {
                {"Kiran Desai", "kiran@crewova.io", "Senior Java & Spring Cloud Architect", "EXPERT", "7", "62", "6900", "2600", "PER_MONTH", "40", "4.9", "30", "Java,Spring Boot,REST API,DevOps"},
                {"Meera Iyer", "meera@crewova.io", "UI/UX Design Lead & Design Systems", "EXPERT", "5", "54", "5900", "2150", "PER_PROJECT_DEADLINE", "35", "4.8", "20", "UI/UX Design,HTML/CSS,React"},
                {"Noah Sterling", "noah@crewova.io", "Backend MySQL & API Specialist", "INTERMEDIATE", "3", "41", "4500", "1650", "PER_TASK_FIXED", "35", "4.7", "12", "MySQL,Spring Boot,REST API"},
                {"Ava Jenkins", "ava@crewova.io", "Junior Frontend & CSS Developer", "BEGINNER", "1", "21", "2300", "850", "HOURLY", "30", "4.5", "3", "HTML/CSS,React,UI/UX Design"},
                {"Vikram Singh", "vikram@crewova.io", "DevOps & Kubernetes Engineer", "EXPERT", "6", "60", "6600", "2400", "PER_MONTH", "35", "4.9", "24", "DevOps,Python,Spring Boot"},
                {"Grace Liu", "grace@crewova.io", "QA Automation & Performance Tester", "INTERMEDIATE", "3", "35", "3900", "1450", "PER_TASK_FIXED", "35", "4.7", "15", "QA Testing,Java,REST API"},
                {"Mateo Cruz", "mateo@crewova.io", "React & Next.js Frontend Developer", "INTERMEDIATE", "4", "47", "5100", "1900", "PER_PROJECT_DEADLINE", "35", "4.8", "17", "React,HTML/CSS,UI/UX Design"},
                {"Sana Khan", "sana@crewova.io", "Junior QA & Manual Testing Analyst", "BEGINNER", "1", "20", "2200", "800", "PER_TASK_FIXED", "30", "4.6", "2", "QA Testing,HTML/CSS"},
                {"Leo Zhang", "leo@crewova.io", "Python Data & ML Pipeline Engineer", "EXPERT", "5", "58", "6300", "2300", "PER_MONTH", "35", "4.9", "21", "Python,MySQL,REST API"},
                {"Olivia Ross", "olivia@crewova.io", "Full-Stack Java & React Engineer", "INTERMEDIATE", "3", "43", "4700", "1750", "HOURLY", "35", "4.7", "11", "Java,React,MySQL"},
                {"Tariq Ali", "tariq@crewova.io", "Junior SQL & Backend Associate", "BEGINNER", "1", "23", "2500", "920", "PER_TASK_FIXED", "30", "4.5", "4", "MySQL,Java,Spring Boot"},
                {"Emily Foster", "emily@crewova.io", "Product UI/UX & Wireframe Specialist", "INTERMEDIATE", "3", "39", "4200", "1550", "PER_PROJECT_DEADLINE", "30", "4.7", "13", "UI/UX Design,HTML/CSS"},
                {"Siddharth Nair", "siddharth@crewova.io", "Senior Spring Boot & Security Engineer", "EXPERT", "6", "61", "6700", "2500", "PER_MONTH", "40", "4.9", "26", "Java,Spring Boot,MySQL,REST API"},
                {"Clara Weber", "clara@crewova.io", "Frontend React & Accessibility Lead", "EXPERT", "5", "53", "5800", "2100", "PER_TASK_FIXED", "35", "4.8", "19", "React,HTML/CSS,UI/UX Design"},
                {"Benny Park", "benny@crewova.io", "Junior Python & QA Engineer", "BEGINNER", "1", "22", "2400", "880", "HOURLY", "30", "4.6", "3", "Python,QA Testing,MySQL"},
                {"Yuki Tanaka", "yuki@crewova.io", "Cloud DevOps & CI/CD Specialist", "INTERMEDIATE", "4", "49", "5300", "1950", "PER_MONTH", "35", "4.8", "14", "DevOps,REST API,Python"},
                {"Nikhil Sharma", "nikhil@crewova.io", "Java Microservices & SQL Developer", "INTERMEDIATE", "3", "44", "4800", "1800", "PER_TASK_FIXED", "35", "4.7", "12", "Java,Spring Boot,MySQL"},
                {"Isabella Rossi", "isabella@crewova.io", "Senior UX Architect & Prototyping", "EXPERT", "5", "55", "6000", "2200", "PER_PROJECT_DEADLINE", "30", "4.9", "22", "UI/UX Design,React,HTML/CSS"},
                {"Samir Patel", "samir@crewova.io", "Junior Frontend & Testing Associate", "BEGINNER", "1", "21", "2350", "860", "PER_TASK_FIXED", "30", "4.5", "2", "HTML/CSS,React,QA Testing"},
                {"Rachel Green", "rachel@crewova.io", "Database Reliability & MySQL Engineer", "EXPERT", "6", "57", "6200", "2300", "PER_MONTH", "35", "4.8", "23", "MySQL,Python,DevOps"},
                {"Kabir Malhotra", "kabir@crewova.io", "Spring Boot & REST API Developer", "INTERMEDIATE", "3", "42", "4600", "1700", "HOURLY", "35", "4.7", "10", "Java,Spring Boot,REST API"},
                {"Zoe Mitchell", "zoe@crewova.io", "React UI & Component Engineer", "INTERMEDIATE", "4", "46", "5000", "1850", "PER_PROJECT_DEADLINE", "35", "4.8", "15", "React,HTML/CSS,UI/UX Design"},
                {"Harish Menon", "harish@crewova.io", "QA Lead & Integration Testing", "EXPERT", "5", "50", "5500", "2000", "PER_TASK_FIXED", "35", "4.9", "25", "QA Testing,Spring Boot,MySQL"},
                {"Nina Alvarez", "nina@crewova.io", "Junior UI/UX & HTML Designer", "BEGINNER", "1", "23", "2500", "900", "HOURLY", "30", "4.6", "4", "UI/UX Design,HTML/CSS"},
                {"Owen Wright", "owen@crewova.io", "Full-Stack Python & DevOps Engineer", "INTERMEDIATE", "4", "48", "5200", "1900", "PER_MONTH", "35", "4.7", "14", "Python,DevOps,MySQL"},
                {"Divya Krishnan", "divya@crewova.io", "Senior Java & MySQL Architect", "EXPERT", "7", "63", "7000", "2650", "PER_TASK_FIXED", "40", "4.9", "31", "Java,Spring Boot,MySQL,REST API"},
                {"Felix Hoffmann", "felix@crewova.io", "Frontend React & QA Developer", "INTERMEDIATE", "3", "40", "4400", "1600", "PER_PROJECT_DEADLINE", "35", "4.6", "9", "React,HTML/CSS,QA Testing"},
                {"Ananya Roy", "ananya@crewova.io", "Junior Data & Python Developer", "BEGINNER", "1", "24", "2600", "950", "HOURLY", "30", "4.5", "3", "Python,MySQL,QA Testing"},
                {"Marcus Vance", "marcus@crewova.io", "DevOps & REST API Engineer", "EXPERT", "5", "59", "6400", "2350", "PER_MONTH", "35", "4.8", "20", "DevOps,REST API,Spring Boot"},
                {"Tessa Kim", "tessa@crewova.io", "UI/UX & Frontend Integrator", "INTERMEDIATE", "3", "41", "4500", "1680", "PER_TASK_FIXED", "30", "4.7", "11", "UI/UX Design,React,HTML/CSS"},
                {"Ritesh Agarwal", "ritesh@crewova.io", "Backend Spring Boot & SQL Engineer", "INTERMEDIATE", "4", "45", "4900", "1820", "PER_PROJECT_DEADLINE", "35", "4.8", "16", "Java,Spring Boot,MySQL"},
                {"Lydia Vance", "lydia@crewova.io", "Junior QA & Documentation Specialist", "BEGINNER", "1", "20", "2200", "820", "PER_TASK_FIXED", "30", "4.6", "2", "QA Testing,HTML/CSS"},
                {"Gaurav Kulkarni", "gaurav@crewova.io", "Senior Full-Stack Java & React Lead", "EXPERT", "6", "60", "6600", "2450", "PER_MONTH", "40", "4.9", "27", "Java,Spring Boot,React,MySQL"},
                {"Sienna Brooks", "sienna@crewova.io", "Python Analytics & BI Developer", "INTERMEDIATE", "3", "43", "4700", "1720", "HOURLY", "35", "4.7", "12", "Python,MySQL,UI/UX Design"},
                {"Devansh Kapoor", "devansh@crewova.io", "Junior Backend & API Developer", "BEGINNER", "1", "25", "2700", "980", "PER_TASK_FIXED", "30", "4.6", "4", "Java,Spring Boot,REST API"}
        };
        for (String[] row : extraTalent) {
            ensureFreelancer(row[0], row[1], row[2],
                    ExperienceLevel.valueOf(row[3]),
                    Integer.parseInt(row[4]),
                    Double.parseDouble(row[5]),
                    Double.parseDouble(row[6]),
                    Double.parseDouble(row[7]),
                    PaymentModel.valueOf(row[8]),
                    Integer.parseInt(row[9]),
                    Double.parseDouble(row[10]),
                    Integer.parseInt(row[11]),
                    Set.of(row[12].split(",")));
        }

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

        // Advance first 2 tasks slightly and mark seeded team as ACCEPTED
        List<ProjectTask> seededTasks = taskRepo.findByProjectIdOrderByOrderIndexAsc(seeded.getId());
        for (ProjectTask st : seededTasks) {
            st.setMemberApprovalStatus(MemberApprovalStatus.ACCEPTED);
            taskRepo.save(st);
        }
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
