# Crewova — Collaborative Freelancing Platform with Smart Team Formation & Project Recovery

**Crewova** is a full-stack SaaS freelancing platform built with **HTML/CSS/JavaScript**, **Spring Boot 3 (Java 21)**, and **MySQL 8**.

## Key Features
1. **Smart Team Formation (`TeamRecommendationService`)**:
   - Decomposes projects into dependency-linked tasks using predefined templates (or custom skills).
   - Recommends complementary freelancers based on skill match, availability, expected hourly rates vs. budget, and experience level.
   - Matches beginners to `beginnerFriendly` individual tasks to create entry-level opportunities.
   - Flags **Single-Point-of-Failure (SPOF)** tasks where only one team member possesses the required skill.
2. **Dependency-Aware Project Recovery (`ProjectRecoveryService`)**:
   - When a freelancer withdraws, Crewova identifies all unfinished tasks and downstream dependent tasks.
   - Compares **Internal Redistribution** (reusing existing team members with matching skills and capacity) vs. **External Replacement**, and calculates **Cost Savings** and **Days Saved** against a **Manual Reassignment** baseline.
   - Clients review the revised cost and completion date before approving the recovery plan.
3. **Collaborative Task Execution & Evaluation**:
   - Progress tracking (`0–100%`), deliverable notes, client approval & ratings, and a live **Recovery Evaluation** dashboard.

## Running Locally

### Option 1: MySQL 8 (Default)
1. Ensure MySQL 8 is running on `localhost:3306`.
2. Set credentials if different from `root`/`root`:
   ```powershell
   $env:CREWOVA_DB_USER="root"
   $env:CREWOVA_DB_PASS="your_password"
   ```
   (Optional DDL reference is in `database/schema.sql`; Spring JPA also auto-creates `crewova` and its tables.)
3. Run:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

### Option 2: Quick In-Memory H2 Demo
```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Then open **http://localhost:8080** in your browser.

## Running Tests
```powershell
.\mvnw.cmd test
```
