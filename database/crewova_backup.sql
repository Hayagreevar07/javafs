-- MySQL dump 10.13  Distrib 8.0.45, for Win64 (x86_64)
--
-- Host: localhost    Database: crewova
-- ------------------------------------------------------
-- Server version	8.0.45

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `crewova`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `crewova` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `crewova`;

--
-- Table structure for table `chat_messages`
--

DROP TABLE IF EXISTS `chat_messages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `chat_messages` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `message` varchar(2000) NOT NULL,
  `sender_role` enum('CLIENT','FREELANCER','ORGANIZATION') NOT NULL,
  `sent_at` datetime(6) DEFAULT NULL,
  `project_id` bigint NOT NULL,
  `sender_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKp9abl798sxk8na4uw32wnue8h` (`project_id`),
  KEY `FKh9ws4boomppukkf0fngm6v1s0` (`sender_id`),
  CONSTRAINT `FKh9ws4boomppukkf0fngm6v1s0` FOREIGN KEY (`sender_id`) REFERENCES `user_accounts` (`id`),
  CONSTRAINT `FKp9abl798sxk8na4uw32wnue8h` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `chat_messages`
--

LOCK TABLES `chat_messages` WRITE;
/*!40000 ALTER TABLE `chat_messages` DISABLE KEYS */;
/*!40000 ALTER TABLE `chat_messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `freelancer_profiles`
--

DROP TABLE IF EXISTS `freelancer_profiles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `freelancer_profiles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `allocated_hours` int NOT NULL,
  `availability_status` enum('AVAILABLE','BUSY','UNAVAILABLE') NOT NULL,
  `completed_tasks_count` int NOT NULL,
  `experience_level` enum('BEGINNER','EXPERT','INTERMEDIATE') NOT NULL,
  `headline` varchar(255) NOT NULL,
  `hourly_rate` decimal(10,2) NOT NULL,
  `max_concurrent_tasks` int NOT NULL,
  `monthly_rate` decimal(10,2) DEFAULT NULL,
  `preferred_billing_model` enum('HOURLY','PER_MONTH','PER_PROJECT_DEADLINE','PER_TASK_FIXED') NOT NULL,
  `project_rate` decimal(10,2) DEFAULT NULL,
  `rating` double NOT NULL,
  `weekly_capacity_hours` int NOT NULL,
  `years_experience` int NOT NULL,
  `user_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqebdi95wmc2dsa8ai34tyv7vm` (`user_id`),
  CONSTRAINT `FKjx0q7gfs99388mxp91seh31k5` FOREIGN KEY (`user_id`) REFERENCES `user_accounts` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=53 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `freelancer_profiles`
--

LOCK TABLES `freelancer_profiles` WRITE;
/*!40000 ALTER TABLE `freelancer_profiles` DISABLE KEYS */;
INSERT INTO `freelancer_profiles` VALUES (1,0,'AVAILABLE',28,'EXPERT','Senior UI/UX & Frontend Architect',55.00,3,6200.00,'PER_MONTH',2200.00,4.9,35,6,4),(2,14,'AVAILABLE',23,'EXPERT','Spring Boot & MySQL Backend Engineer',60.00,3,6800.00,'PER_TASK_FIXED',2500.00,4.8,40,5,5),(3,0,'AVAILABLE',14,'INTERMEDIATE','Full-Stack Java & React Developer',42.00,3,4600.00,'PER_PROJECT_DEADLINE',1750.00,4.7,35,3,6),(4,24,'AVAILABLE',3,'BEGINNER','Junior Frontend & QA Specialist',22.00,3,2400.00,'PER_TASK_FIXED',900.00,4.6,30,1,7),(5,0,'AVAILABLE',2,'BEGINNER','Junior Data & Python Analyst',24.00,3,2600.00,'HOURLY',950.00,4.5,30,1,8),(6,0,'AVAILABLE',16,'INTERMEDIATE','Cloud DevOps & API Integrator',48.00,3,5200.00,'PER_MONTH',1900.00,4.8,30,4,9),(7,16,'AVAILABLE',11,'INTERMEDIATE','Product Designer & Prototyping Lead',40.00,3,4300.00,'PER_PROJECT_DEADLINE',1600.00,4.7,25,3,10),(8,0,'UNAVAILABLE',19,'EXPERT','Senior Spring Boot & Microservices Engineer',58.00,3,6400.00,'PER_TASK_FIXED',2300.00,4.9,40,6,11),(9,0,'AVAILABLE',12,'INTERMEDIATE','React & TypeScript Frontend Engineer',44.00,3,4800.00,'PER_MONTH',1800.00,4.8,35,3,12),(10,0,'AVAILABLE',15,'INTERMEDIATE','MySQL DBA & Backend Developer',46.00,3,5000.00,'PER_TASK_FIXED',1850.00,4.7,35,4,13),(11,16,'AVAILABLE',21,'EXPERT','UI/UX Researcher & Visual Designer',52.00,3,5700.00,'PER_PROJECT_DEADLINE',2100.00,4.9,30,5,14),(12,0,'AVAILABLE',10,'INTERMEDIATE','QA Automation & Release Engineer',34.00,3,3800.00,'PER_TASK_FIXED',1400.00,4.7,35,3,15),(13,14,'AVAILABLE',4,'BEGINNER','Junior React & QA Associate',23.00,3,2500.00,'HOURLY',920.00,4.6,30,1,16),(14,0,'AVAILABLE',17,'EXPERT','DevOps, Docker & Python Engineer',56.00,3,6100.00,'PER_MONTH',2250.00,4.8,35,5,17),(15,28,'BUSY',3,'BEGINNER','Junior Backend & SQL Developer',25.00,3,2700.00,'PER_TASK_FIXED',1000.00,4.5,30,1,18),(16,0,'AVAILABLE',13,'INTERMEDIATE','Full-Stack Python & React Engineer',45.00,3,4900.00,'PER_PROJECT_DEADLINE',1800.00,4.8,35,4,19),(17,0,'AVAILABLE',30,'EXPERT','Senior Java & Spring Cloud Architect',62.00,3,6900.00,'PER_MONTH',2600.00,4.9,40,7,20),(18,0,'AVAILABLE',20,'EXPERT','UI/UX Design Lead & Design Systems',54.00,3,5900.00,'PER_PROJECT_DEADLINE',2150.00,4.8,35,5,21),(19,0,'AVAILABLE',12,'INTERMEDIATE','Backend MySQL & API Specialist',41.00,3,4500.00,'PER_TASK_FIXED',1650.00,4.7,35,3,22),(20,0,'AVAILABLE',3,'BEGINNER','Junior Frontend & CSS Developer',21.00,3,2300.00,'HOURLY',850.00,4.5,30,1,23),(21,0,'AVAILABLE',24,'EXPERT','DevOps & Kubernetes Engineer',60.00,3,6600.00,'PER_MONTH',2400.00,4.9,35,6,24),(22,0,'AVAILABLE',15,'INTERMEDIATE','QA Automation & Performance Tester',35.00,3,3900.00,'PER_TASK_FIXED',1450.00,4.7,35,3,25),(23,0,'AVAILABLE',17,'INTERMEDIATE','React & Next.js Frontend Developer',47.00,3,5100.00,'PER_PROJECT_DEADLINE',1900.00,4.8,35,4,26),(24,14,'AVAILABLE',2,'BEGINNER','Junior QA & Manual Testing Analyst',20.00,3,2200.00,'PER_TASK_FIXED',800.00,4.6,30,1,27),(25,0,'AVAILABLE',21,'EXPERT','Python Data & ML Pipeline Engineer',58.00,3,6300.00,'PER_MONTH',2300.00,4.9,35,5,28),(26,0,'AVAILABLE',11,'INTERMEDIATE','Full-Stack Java & React Engineer',43.00,3,4700.00,'HOURLY',1750.00,4.7,35,3,29),(27,0,'AVAILABLE',4,'BEGINNER','Junior SQL & Backend Associate',23.00,3,2500.00,'PER_TASK_FIXED',920.00,4.5,30,1,30),(28,0,'AVAILABLE',13,'INTERMEDIATE','Product UI/UX & Wireframe Specialist',39.00,3,4200.00,'PER_PROJECT_DEADLINE',1550.00,4.7,30,3,31),(29,0,'AVAILABLE',26,'EXPERT','Senior Spring Boot & Security Engineer',61.00,3,6700.00,'PER_MONTH',2500.00,4.9,40,6,32),(30,28,'AVAILABLE',19,'EXPERT','Frontend React & Accessibility Lead',53.00,3,5800.00,'PER_TASK_FIXED',2100.00,4.8,35,5,33),(31,0,'AVAILABLE',3,'BEGINNER','Junior Python & QA Engineer',22.00,3,2400.00,'HOURLY',880.00,4.6,30,1,34),(32,0,'AVAILABLE',14,'INTERMEDIATE','Cloud DevOps & CI/CD Specialist',49.00,3,5300.00,'PER_MONTH',1950.00,4.8,35,4,35),(33,0,'AVAILABLE',12,'INTERMEDIATE','Java Microservices & SQL Developer',44.00,3,4800.00,'PER_TASK_FIXED',1800.00,4.7,35,3,36),(34,0,'AVAILABLE',22,'EXPERT','Senior UX Architect & Prototyping',55.00,3,6000.00,'PER_PROJECT_DEADLINE',2200.00,4.9,30,5,37),(35,0,'UNAVAILABLE',2,'BEGINNER','Junior Frontend & Testing Associate',21.00,3,2350.00,'PER_TASK_FIXED',860.00,4.5,30,1,38),(36,0,'AVAILABLE',23,'EXPERT','Database Reliability & MySQL Engineer',57.00,3,6200.00,'PER_MONTH',2300.00,4.8,35,6,39),(37,0,'AVAILABLE',10,'INTERMEDIATE','Spring Boot & REST API Developer',42.00,3,4600.00,'HOURLY',1700.00,4.7,35,3,40),(38,0,'AVAILABLE',15,'INTERMEDIATE','React UI & Component Engineer',46.00,3,5000.00,'PER_PROJECT_DEADLINE',1850.00,4.8,35,4,41),(39,14,'AVAILABLE',25,'EXPERT','QA Lead & Integration Testing',50.00,3,5500.00,'PER_TASK_FIXED',2000.00,4.9,35,5,42),(40,0,'AVAILABLE',4,'BEGINNER','Junior UI/UX & HTML Designer',23.00,3,2500.00,'HOURLY',900.00,4.6,30,1,43),(41,0,'AVAILABLE',14,'INTERMEDIATE','Full-Stack Python & DevOps Engineer',48.00,3,5200.00,'PER_MONTH',1900.00,4.7,35,4,44),(42,0,'AVAILABLE',31,'EXPERT','Senior Java & MySQL Architect',63.00,3,7000.00,'PER_TASK_FIXED',2650.00,4.9,40,7,45),(43,0,'AVAILABLE',9,'INTERMEDIATE','Frontend React & QA Developer',40.00,3,4400.00,'PER_PROJECT_DEADLINE',1600.00,4.6,35,3,46),(44,0,'AVAILABLE',3,'BEGINNER','Junior Data & Python Developer',24.00,3,2600.00,'HOURLY',950.00,4.5,30,1,47),(45,0,'AVAILABLE',20,'EXPERT','DevOps & REST API Engineer',59.00,3,6400.00,'PER_MONTH',2350.00,4.8,35,5,48),(46,0,'AVAILABLE',11,'INTERMEDIATE','UI/UX & Frontend Integrator',41.00,3,4500.00,'PER_TASK_FIXED',1680.00,4.7,30,3,49),(47,0,'AVAILABLE',16,'INTERMEDIATE','Backend Spring Boot & SQL Engineer',45.00,3,4900.00,'PER_PROJECT_DEADLINE',1820.00,4.8,35,4,50),(48,0,'AVAILABLE',2,'BEGINNER','Junior QA & Documentation Specialist',20.00,3,2200.00,'PER_TASK_FIXED',820.00,4.6,30,1,51),(49,0,'AVAILABLE',27,'EXPERT','Senior Full-Stack Java & React Lead',60.00,3,6600.00,'PER_MONTH',2450.00,4.9,40,6,52),(50,0,'AVAILABLE',12,'INTERMEDIATE','Python Analytics & BI Developer',43.00,3,4700.00,'HOURLY',1720.00,4.7,35,3,53),(51,28,'BUSY',4,'BEGINNER','Junior Backend & API Developer',25.00,3,2700.00,'PER_TASK_FIXED',980.00,4.6,30,1,54),(52,0,'AVAILABLE',0,'BEGINNER','Junior Full-Stack Developer',25.00,3,1000.00,'PER_TASK_FIXED',1100.00,4.5,30,1,55);
/*!40000 ALTER TABLE `freelancer_profiles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `freelancer_skills`
--

DROP TABLE IF EXISTS `freelancer_skills`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `freelancer_skills` (
  `freelancer_id` bigint NOT NULL,
  `skill_name` varchar(255) DEFAULT NULL,
  KEY `FKa8qexj5k6v7fiw1wo0re4thec` (`freelancer_id`),
  CONSTRAINT `FKa8qexj5k6v7fiw1wo0re4thec` FOREIGN KEY (`freelancer_id`) REFERENCES `freelancer_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `freelancer_skills`
--

LOCK TABLES `freelancer_skills` WRITE;
/*!40000 ALTER TABLE `freelancer_skills` DISABLE KEYS */;
INSERT INTO `freelancer_skills` VALUES (1,'HTML/CSS'),(1,'UI/UX Design'),(1,'React'),(2,'REST API'),(2,'Java'),(2,'MySQL'),(2,'Spring Boot'),(3,'React'),(3,'Java'),(3,'MySQL'),(3,'Spring Boot'),(4,'QA Testing'),(4,'HTML/CSS'),(4,'React'),(5,'QA Testing'),(5,'MySQL'),(5,'Python'),(6,'REST API'),(6,'DevOps'),(6,'Spring Boot'),(7,'HTML/CSS'),(7,'UI/UX Design'),(8,'REST API'),(8,'Spring Boot'),(8,'MySQL'),(8,'Java'),(9,'HTML/CSS'),(9,'React'),(9,'UI/UX Design'),(10,'Java'),(10,'Spring Boot'),(10,'MySQL'),(11,'HTML/CSS'),(11,'React'),(11,'UI/UX Design'),(12,'REST API'),(12,'QA Testing'),(12,'Java'),(13,'HTML/CSS'),(13,'QA Testing'),(13,'React'),(14,'REST API'),(14,'DevOps'),(14,'Python'),(14,'MySQL'),(15,'Java'),(15,'Spring Boot'),(15,'MySQL'),(16,'UI/UX Design'),(16,'React'),(16,'Python'),(16,'MySQL'),(17,'Spring Boot'),(17,'REST API'),(17,'DevOps'),(17,'Java'),(18,'HTML/CSS'),(18,'UI/UX Design'),(18,'React'),(19,'REST API'),(19,'MySQL'),(19,'Spring Boot'),(20,'HTML/CSS'),(20,'UI/UX Design'),(20,'React'),(21,'DevOps'),(21,'Spring Boot'),(21,'Python'),(22,'QA Testing'),(22,'REST API'),(22,'Java'),(23,'HTML/CSS'),(23,'UI/UX Design'),(23,'React'),(24,'HTML/CSS'),(24,'QA Testing'),(25,'REST API'),(25,'MySQL'),(25,'Python'),(26,'MySQL'),(26,'Java'),(26,'React'),(27,'MySQL'),(27,'Spring Boot'),(27,'Java'),(28,'HTML/CSS'),(28,'UI/UX Design'),(29,'Spring Boot'),(29,'REST API'),(29,'Java'),(29,'MySQL'),(30,'HTML/CSS'),(30,'UI/UX Design'),(30,'React'),(31,'QA Testing'),(31,'MySQL'),(31,'Python'),(32,'REST API'),(32,'DevOps'),(32,'Python'),(33,'MySQL'),(33,'Spring Boot'),(33,'Java'),(34,'HTML/CSS'),(34,'UI/UX Design'),(34,'React'),(35,'QA Testing'),(35,'HTML/CSS'),(35,'React'),(36,'DevOps'),(36,'MySQL'),(36,'Python'),(37,'REST API'),(37,'Spring Boot'),(37,'Java'),(38,'HTML/CSS'),(38,'UI/UX Design'),(38,'React'),(39,'QA Testing'),(39,'MySQL'),(39,'Spring Boot'),(40,'HTML/CSS'),(40,'UI/UX Design'),(41,'DevOps'),(41,'MySQL'),(41,'Python'),(42,'Spring Boot'),(42,'REST API'),(42,'Java'),(42,'MySQL'),(43,'QA Testing'),(43,'HTML/CSS'),(43,'React'),(44,'QA Testing'),(44,'MySQL'),(44,'Python'),(45,'REST API'),(45,'DevOps'),(45,'Spring Boot'),(46,'HTML/CSS'),(46,'UI/UX Design'),(46,'React'),(47,'MySQL'),(47,'Spring Boot'),(47,'Java'),(48,'HTML/CSS'),(48,'QA Testing'),(49,'Spring Boot'),(49,'React'),(49,'Java'),(49,'MySQL'),(50,'MySQL'),(50,'Python'),(50,'UI/UX Design'),(51,'REST API'),(51,'Spring Boot'),(51,'Java'),(52,'HTML/CSS');
/*!40000 ALTER TABLE `freelancer_skills` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_applications`
--

DROP TABLE IF EXISTS `project_applications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_applications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `applied_at` datetime(6) DEFAULT NULL,
  `company_note` varchar(500) DEFAULT NULL,
  `cover_note` varchar(1500) DEFAULT NULL,
  `proposed_rate` decimal(10,2) DEFAULT NULL,
  `status` enum('ACCEPTED','PENDING','REJECTED') NOT NULL,
  `applicant_id` bigint NOT NULL,
  `project_id` bigint NOT NULL,
  `task_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKkdayk2gdoahn9ftvfxravar3l` (`applicant_id`),
  KEY `FKc6jq10knr6gi8us7c7dvexjhd` (`project_id`),
  KEY `FKfyrlw9ish3a6361f6fy0w6e6n` (`task_id`),
  CONSTRAINT `FKc6jq10knr6gi8us7c7dvexjhd` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`),
  CONSTRAINT `FKfyrlw9ish3a6361f6fy0w6e6n` FOREIGN KEY (`task_id`) REFERENCES `project_tasks` (`id`),
  CONSTRAINT `FKkdayk2gdoahn9ftvfxravar3l` FOREIGN KEY (`applicant_id`) REFERENCES `freelancer_profiles` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_applications`
--

LOCK TABLES `project_applications` WRITE;
/*!40000 ALTER TABLE `project_applications` DISABLE KEYS */;
/*!40000 ALTER TABLE `project_applications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_required_skills`
--

DROP TABLE IF EXISTS `project_required_skills`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_required_skills` (
  `project_id` bigint NOT NULL,
  `skill_name` varchar(255) DEFAULT NULL,
  KEY `FKg4n55mo87tvts0jhvlppgvupe` (`project_id`),
  CONSTRAINT `FKg4n55mo87tvts0jhvlppgvupe` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_required_skills`
--

LOCK TABLES `project_required_skills` WRITE;
/*!40000 ALTER TABLE `project_required_skills` DISABLE KEYS */;
INSERT INTO `project_required_skills` VALUES (4,'QA Testing'),(4,'UI/UX Design'),(4,'MySQL'),(4,'Spring Boot'),(4,'React'),(5,'QA Testing'),(5,'UI/UX Design'),(5,'MySQL'),(5,'Spring Boot'),(5,'React');
/*!40000 ALTER TABLE `project_required_skills` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_tasks`
--

DROP TABLE IF EXISTS `project_tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_tasks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `beginner_friendly` bit(1) NOT NULL,
  `capacity_size` enum('LARGE','MEDIUM','SMALL') NOT NULL,
  `client_feedback` varchar(1000) DEFAULT NULL,
  `client_rating` int DEFAULT NULL,
  `deliverable_notes` varchar(1000) DEFAULT NULL,
  `depends_on_task_id` bigint DEFAULT NULL,
  `description` varchar(500) DEFAULT NULL,
  `estimated_cost` decimal(10,2) DEFAULT NULL,
  `estimated_hours` int NOT NULL,
  `order_index` int NOT NULL,
  `progress_percent` int NOT NULL,
  `required_skill` varchar(255) NOT NULL,
  `single_point_of_failure` bit(1) NOT NULL,
  `status` enum('APPROVED','AT_RISK','IN_PROGRESS','RECOVERED','SUBMITTED','TODO','UNASSIGNED') NOT NULL,
  `task_level` enum('CRITICAL','HIGH','LOW','MEDIUM') NOT NULL,
  `title` varchar(255) NOT NULL,
  `freelancer_id` bigint DEFAULT NULL,
  `project_id` bigint NOT NULL,
  `member_approval_status` enum('ACCEPTED','DECLINED','PENDING_MEMBER') NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKpso9dlcrhqdhlvxb8xt6r33fm` (`freelancer_id`),
  KEY `FKhsx8wvsrs7t8x9hq10jncbisx` (`project_id`),
  CONSTRAINT `FKhsx8wvsrs7t8x9hq10jncbisx` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`),
  CONSTRAINT `FKpso9dlcrhqdhlvxb8xt6r33fm` FOREIGN KEY (`freelancer_id`) REFERENCES `freelancer_profiles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_tasks`
--

LOCK TABLES `project_tasks` WRITE;
/*!40000 ALTER TABLE `project_tasks` DISABLE KEYS */;
INSERT INTO `project_tasks` VALUES (16,_binary '\0','MEDIUM',NULL,NULL,NULL,NULL,'Create responsive Figma/HTML prototypes.',1123.20,16,1,0,'UI/UX Design',_binary '','TODO','MEDIUM','UI/UX Wireframes & Design System',11,4,'ACCEPTED'),(17,_binary '\0','SMALL',NULL,NULL,NULL,NULL,'Design normalized relational tables & indexes.',1050.00,14,2,0,'MySQL',_binary '\0','RECOVERED','HIGH','MySQL Database Schema & Models',2,4,'ACCEPTED'),(18,_binary '\0','LARGE',NULL,NULL,NULL,17,'Implement core endpoints and services.',1290.00,28,3,0,'Spring Boot',_binary '\0','TODO','CRITICAL','Spring Boot REST API & Business Logic',15,4,'ACCEPTED'),(19,_binary '\0','LARGE',NULL,NULL,NULL,16,'Build interactive HTML/CSS/JS views.',924.00,24,4,0,'React',_binary '\0','TODO','HIGH','Frontend Dashboard Integration',4,4,'ACCEPTED'),(20,_binary '','SMALL',NULL,NULL,NULL,18,'Write test cases and verify user flows.',230.00,14,5,0,'QA Testing',_binary '\0','TODO','LOW','End-to-End QA & Test Suite',13,4,'ACCEPTED'),(21,_binary '\0','MEDIUM',NULL,NULL,'',NULL,'Create responsive Figma/HTML prototypes.',1144.80,16,1,42,'UI/UX Design',_binary '','IN_PROGRESS','MEDIUM','UI/UX Wireframes & Design System',30,5,'ACCEPTED'),(22,_binary '\0','SMALL',NULL,NULL,NULL,NULL,'Design normalized relational tables & indexes.',875.00,14,2,0,'MySQL',_binary '','TODO','HIGH','MySQL Database Schema & Models',39,5,'ACCEPTED'),(23,_binary '\0','LARGE',NULL,NULL,NULL,22,'Implement core endpoints and services.',1290.00,28,3,0,'Spring Boot',_binary '\0','TODO','CRITICAL','Spring Boot REST API & Business Logic',51,5,'ACCEPTED'),(24,_binary '\0','LARGE',NULL,NULL,'',21,'Build interactive HTML/CSS/JS views.',1090.74,24,4,51,'React',_binary '','RECOVERED','HIGH','Frontend Dashboard Integration',30,5,'ACCEPTED'),(25,_binary '','SMALL',NULL,NULL,NULL,23,'Write test cases and verify user flows.',200.00,14,5,0,'QA Testing',_binary '\0','TODO','LOW','End-to-End QA & Test Suite',24,5,'ACCEPTED');
/*!40000 ALTER TABLE `project_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `project_templates`
--

DROP TABLE IF EXISTS `project_templates`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `project_templates` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category` varchar(255) NOT NULL,
  `default_duration_days` int NOT NULL,
  `description` varchar(1000) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `project_templates`
--

LOCK TABLES `project_templates` WRITE;
/*!40000 ALTER TABLE `project_templates` DISABLE KEYS */;
INSERT INTO `project_templates` VALUES (1,'SaaS Products',21,'End-to-end SaaS web app with UI/UX design, MySQL schema, Spring Boot API, frontend, and QA.','Full-Stack SaaS MVP'),(2,'Web Commerce',18,'Scalable storefront with catalog, cart, checkout API, and automated QA.','E-Commerce Storefront'),(3,'Data & BI',15,'Interactive analytics portal with Python data pipeline, SQL warehouse, and dashboard.','Analytics & Reporting Portal');
/*!40000 ALTER TABLE `project_templates` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `projects`
--

DROP TABLE IF EXISTS `projects`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `projects` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `budget` decimal(12,2) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `deadline` date NOT NULL,
  `description` varchar(1500) DEFAULT NULL,
  `estimated_completion_date` date DEFAULT NULL,
  `estimated_cost` decimal(12,2) DEFAULT NULL,
  `payment_model` enum('HOURLY','PER_MONTH','PER_PROJECT_DEADLINE','PER_TASK_FIXED') NOT NULL,
  `remaining_budget` decimal(12,2) DEFAULT NULL,
  `status` enum('ACTIVE','COMPLETED','DRAFT','RECOMMENDED','RECOVERY_NEEDED') NOT NULL,
  `template_id` bigint DEFAULT NULL,
  `title` varchar(255) NOT NULL,
  `client_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK9y5hel3nevio5u8npely97kpm` (`client_id`),
  CONSTRAINT `FK9y5hel3nevio5u8npely97kpm` FOREIGN KEY (`client_id`) REFERENCES `user_accounts` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `projects`
--

LOCK TABLES `projects` WRITE;
/*!40000 ALTER TABLE `projects` DISABLE KEYS */;
INSERT INTO `projects` VALUES (4,4800.00,'2026-12-16 05:01:27.626953','2027-01-06','firee','2026-12-31',4617.20,'PER_TASK_FIXED',4800.00,'ACTIVE',1,'Freelancing site',1),(5,4800.00,'2026-12-16 09:58:03.076371','2027-01-06','Full stack ','2026-12-29',4600.54,'PER_TASK_FIXED',4800.00,'ACTIVE',1,'Freelancing site with recovery system',2);
/*!40000 ALTER TABLE `projects` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `recovery_plans`
--

DROP TABLE IF EXISTS `recovery_plans`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `recovery_plans` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cost_savings_vs_manual` decimal(12,2) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `days_saved_vs_manual` int NOT NULL,
  `manual_baseline_completion_date` date DEFAULT NULL,
  `manual_baseline_cost` decimal(12,2) DEFAULT NULL,
  `reassignments_json` text,
  `revised_completion_date` date DEFAULT NULL,
  `revised_total_cost` decimal(12,2) DEFAULT NULL,
  `status` varchar(255) NOT NULL,
  `strategy` enum('EXTERNAL_REPLACEMENT','HYBRID_RECOVERY','INTERNAL_REDISTRIBUTION') NOT NULL,
  `summary` varchar(1500) DEFAULT NULL,
  `project_id` bigint NOT NULL,
  `withdrawn_freelancer_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKjy2s3xrwhwijgmuk4u1d8u49u` (`project_id`),
  KEY `FK917mt1g11wlcja984g0s2aljh` (`withdrawn_freelancer_id`),
  CONSTRAINT `FK917mt1g11wlcja984g0s2aljh` FOREIGN KEY (`withdrawn_freelancer_id`) REFERENCES `freelancer_profiles` (`id`),
  CONSTRAINT `FKjy2s3xrwhwijgmuk4u1d8u49u` FOREIGN KEY (`project_id`) REFERENCES `projects` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `recovery_plans`
--

LOCK TABLES `recovery_plans` WRITE;
/*!40000 ALTER TABLE `recovery_plans` DISABLE KEYS */;
INSERT INTO `recovery_plans` VALUES (9,0.00,'2026-12-16 05:02:24.679302',4,'2027-01-04',4491.20,'[{\"taskId\":17,\"taskTitle\":\"MySQL Database Schema & Models\",\"requiredSkill\":\"MySQL\",\"estimatedHours\":14,\"currentProgressPercent\":0,\"fromFreelancerName\":\"Ethan Brooks\",\"toFreelancerId\":2,\"toFreelancerName\":\"Rohan Verma\",\"assignmentType\":\"EXTERNAL_REPLACEMENT\",\"toHourlyRate\":60.00,\"newTaskCost\":1050.00,\"downstreamAffectedCount\":2,\"strategyNote\":\"External replacement matched on skill, rate & availability to protect 2 downstream task(s).\"}]','2026-12-31',4617.20,'APPROVED','EXTERNAL_REPLACEMENT','Detected 1 unfinished task(s) from Ethan Brooks. Recommended EXTERNAL REPLACEMENT (0 internal, 1 external) saving $0 and 4 day(s) vs. manual reassignment.',4,8),(10,366.96,'2026-12-16 09:59:38.950056',4,'2027-01-04',4303.00,'[{\"taskId\":21,\"taskTitle\":\"UI/UX Wireframes & Design System\",\"requiredSkill\":\"UI/UX Design\",\"estimatedHours\":10,\"currentProgressPercent\":42,\"fromFreelancerName\":\"Clara Weber\",\"toFreelancerId\":1,\"toFreelancerName\":\"Maya Lin\",\"assignmentType\":\"EXTERNAL_REPLACEMENT\",\"toHourlyRate\":55.00,\"newTaskCost\":689.04,\"downstreamAffectedCount\":1,\"strategyNote\":\"External replacement matched on skill, rate & availability to protect 1 downstream task(s).\"}]','2026-12-31',3936.04,'CANCELLED','EXTERNAL_REPLACEMENT','Detected 1 unfinished task(s) from Clara Weber. Recommended EXTERNAL REPLACEMENT (0 internal, 1 external) saving $366.96 and 4 day(s) vs. manual reassignment.',5,30),(11,493.26,'2026-12-16 09:59:52.364519',6,'2027-01-04',5093.80,'[{\"taskId\":24,\"taskTitle\":\"Frontend Dashboard Integration\",\"requiredSkill\":\"React\",\"estimatedHours\":12,\"currentProgressPercent\":51,\"fromFreelancerName\":\"Samir Patel\",\"toFreelancerId\":30,\"toFreelancerName\":\"Clara Weber\",\"assignmentType\":\"INTERNAL_TEAM\",\"toHourlyRate\":53.00,\"newTaskCost\":1090.74,\"downstreamAffectedCount\":0,\"strategyNote\":\"Internal team member already knows project context; saves onboarding & ~15% rework.\"}]','2026-12-29',4600.54,'APPROVED','INTERNAL_REDISTRIBUTION','Detected 1 unfinished task(s) from Samir Patel. Recommended INTERNAL REDISTRIBUTION (1 internal, 0 external) saving $493.26 and 6 day(s) vs. manual reassignment.',5,35);
/*!40000 ALTER TABLE `recovery_plans` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `template_tasks`
--

DROP TABLE IF EXISTS `template_tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `template_tasks` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `beginner_friendly` bit(1) NOT NULL,
  `capacity_size` enum('LARGE','MEDIUM','SMALL') NOT NULL,
  `depends_on_order_index` int DEFAULT NULL,
  `description` varchar(500) DEFAULT NULL,
  `estimated_hours` int NOT NULL,
  `order_index` int NOT NULL,
  `required_skill` varchar(255) NOT NULL,
  `task_level` enum('CRITICAL','HIGH','LOW','MEDIUM') NOT NULL,
  `title` varchar(255) NOT NULL,
  `template_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKhjb76o4s3d4e3puckwlawbir7` (`template_id`),
  CONSTRAINT `FKhjb76o4s3d4e3puckwlawbir7` FOREIGN KEY (`template_id`) REFERENCES `project_templates` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `template_tasks`
--

LOCK TABLES `template_tasks` WRITE;
/*!40000 ALTER TABLE `template_tasks` DISABLE KEYS */;
INSERT INTO `template_tasks` VALUES (1,_binary '\0','MEDIUM',NULL,'Create responsive Figma/HTML prototypes.',16,1,'UI/UX Design','MEDIUM','UI/UX Wireframes & Design System',1),(2,_binary '\0','SMALL',NULL,'Design normalized relational tables & indexes.',14,2,'MySQL','HIGH','MySQL Database Schema & Models',1),(3,_binary '\0','LARGE',2,'Implement core endpoints and services.',28,3,'Spring Boot','CRITICAL','Spring Boot REST API & Business Logic',1),(4,_binary '\0','LARGE',1,'Build interactive HTML/CSS/JS views.',24,4,'React','HIGH','Frontend Dashboard Integration',1),(5,_binary '','SMALL',3,'Write test cases and verify user flows.',14,5,'QA Testing','LOW','End-to-End QA & Test Suite',1),(6,_binary '','MEDIUM',NULL,'Responsive product listing and cart UI.',16,1,'HTML/CSS','LOW','Storefront UI & Product Grid',2),(7,_binary '\0','SMALL',NULL,'MySQL schema for inventory and orders.',14,2,'MySQL','MEDIUM','Catalog & Order Database',2),(8,_binary '\0','LARGE',2,'Spring Boot order processing endpoints.',24,3,'Spring Boot','CRITICAL','Checkout & Payment API',2),(9,_binary '','SMALL',3,'Verify cart edge cases and order flow.',12,4,'QA Testing','LOW','Checkout QA & Load Verification',2),(10,_binary '','MEDIUM',NULL,'Python ETL script for metrics.',18,1,'Python','LOW','Data Ingestion & Cleaning Script',3),(11,_binary '\0','SMALL',1,'MySQL aggregation tables & views.',14,2,'MySQL','MEDIUM','Analytics Warehouse Schema',3),(12,_binary '\0','MEDIUM',2,'Interactive charts and KPI cards.',18,3,'UI/UX Design','HIGH','Visualization Dashboard UI',3),(13,_binary '','SMALL',3,'Cross-check metrics against raw data.',10,4,'QA Testing','LOW','Dashboard QA & Data Audit',3);
/*!40000 ALTER TABLE `template_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_accounts`
--

DROP TABLE IF EXISTS `user_accounts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_accounts` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role` enum('CLIENT','FREELANCER','ORGANIZATION') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKf9sl209luxhu4rylls0h1m625` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=56 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_accounts`
--

LOCK TABLES `user_accounts` WRITE;
/*!40000 ALTER TABLE `user_accounts` DISABLE KEYS */;
INSERT INTO `user_accounts` VALUES (1,'2026-12-15 12:05:24.245144','client@crewova.io','Aarav Mehta (FinTech Client)','demo123','CLIENT'),(2,'2026-12-15 12:05:24.315039','org@crewova.io','Apex Tech Organization','demo123','ORGANIZATION'),(3,'2026-12-15 12:05:24.322099','elena@crewova.io','Elena Vance (Retail Client)','demo123','CLIENT'),(4,'2026-12-15 12:05:24.329464','maya@crewova.io','Maya Lin','demo123','FREELANCER'),(5,'2026-12-15 12:05:24.375246','rohan@crewova.io','Rohan Verma','demo123','FREELANCER'),(6,'2026-12-15 12:05:24.394144','sofia@crewova.io','Sofia Patel','demo123','FREELANCER'),(7,'2026-12-15 12:05:24.408013','liam@crewova.io','Liam O\'Connor','demo123','FREELANCER'),(8,'2026-12-15 12:05:24.421075','nadia@crewova.io','Nadia Kim','demo123','FREELANCER'),(9,'2026-12-15 12:05:24.435805','carlos@crewova.io','Carlos Mendez','demo123','FREELANCER'),(10,'2026-12-15 12:05:24.449563','zara@crewova.io','Zara Ahmed','demo123','FREELANCER'),(11,'2026-12-16 04:55:23.093120','ethan@crewova.io','Ethan Brooks','demo123','FREELANCER'),(12,'2026-12-16 04:55:23.222911','priya@crewova.io','Priya Nair','demo123','FREELANCER'),(13,'2026-12-16 04:55:23.245040','lucas@crewova.io','Lucas Silva','demo123','FREELANCER'),(14,'2026-12-16 04:55:23.265783','chloe@crewova.io','Chloe Bennett','demo123','FREELANCER'),(15,'2026-12-16 04:55:23.284808','arjun@crewova.io','Arjun Rao','demo123','FREELANCER'),(16,'2026-12-16 04:55:23.304328','hannah@crewova.io','Hannah Park','demo123','FREELANCER'),(17,'2026-12-16 04:55:23.323638','omar@crewova.io','Omar Hassan','demo123','FREELANCER'),(18,'2026-12-16 04:55:23.346378','rostova@crewova.io','Elena Rostova','demo123','FREELANCER'),(19,'2026-12-16 04:55:23.364780','daniel@crewova.io','Daniel Cho','demo123','FREELANCER'),(20,'2026-12-16 08:15:51.027689','kiran@crewova.io','Kiran Desai','demo123','FREELANCER'),(21,'2026-12-16 08:15:51.177635','meera@crewova.io','Meera Iyer','demo123','FREELANCER'),(22,'2026-12-16 08:15:51.200598','noah@crewova.io','Noah Sterling','demo123','FREELANCER'),(23,'2026-12-16 08:15:51.213637','ava@crewova.io','Ava Jenkins','demo123','FREELANCER'),(24,'2026-12-16 08:15:51.229740','vikram@crewova.io','Vikram Singh','demo123','FREELANCER'),(25,'2026-12-16 08:15:51.265659','grace@crewova.io','Grace Liu','demo123','FREELANCER'),(26,'2026-12-16 08:15:51.291624','mateo@crewova.io','Mateo Cruz','demo123','FREELANCER'),(27,'2026-12-16 08:15:51.295721','sana@crewova.io','Sana Khan','demo123','FREELANCER'),(28,'2026-12-16 08:15:51.327836','leo@crewova.io','Leo Zhang','demo123','FREELANCER'),(29,'2026-12-16 08:15:51.343635','olivia@crewova.io','Olivia Ross','demo123','FREELANCER'),(30,'2026-12-16 08:15:51.359525','tariq@crewova.io','Tariq Ali','demo123','FREELANCER'),(31,'2026-12-16 08:15:51.359525','emily@crewova.io','Emily Foster','demo123','FREELANCER'),(32,'2026-12-16 08:15:51.375358','siddharth@crewova.io','Siddharth Nair','demo123','FREELANCER'),(33,'2026-12-16 08:15:51.391249','clara@crewova.io','Clara Weber','demo123','FREELANCER'),(34,'2026-12-16 08:15:51.412854','benny@crewova.io','Benny Park','demo123','FREELANCER'),(35,'2026-12-16 08:15:51.435122','yuki@crewova.io','Yuki Tanaka','demo123','FREELANCER'),(36,'2026-12-16 08:15:51.455932','nikhil@crewova.io','Nikhil Sharma','demo123','FREELANCER'),(37,'2026-12-16 08:15:51.474101','isabella@crewova.io','Isabella Rossi','demo123','FREELANCER'),(38,'2026-12-16 08:15:51.486616','samir@crewova.io','Samir Patel','demo123','FREELANCER'),(39,'2026-12-16 08:15:51.528716','rachel@crewova.io','Rachel Green','demo123','FREELANCER'),(40,'2026-12-16 08:15:51.554711','kabir@crewova.io','Kabir Malhotra','demo123','FREELANCER'),(41,'2026-12-16 08:15:51.576237','zoe@crewova.io','Zoe Mitchell','demo123','FREELANCER'),(42,'2026-12-16 08:15:51.598280','harish@crewova.io','Harish Menon','demo123','FREELANCER'),(43,'2026-12-16 08:15:51.618638','nina@crewova.io','Nina Alvarez','demo123','FREELANCER'),(44,'2026-12-16 08:15:51.642885','owen@crewova.io','Owen Wright','demo123','FREELANCER'),(45,'2026-12-16 08:15:51.665450','divya@crewova.io','Divya Krishnan','demo123','FREELANCER'),(46,'2026-12-16 08:15:51.697561','felix@crewova.io','Felix Hoffmann','demo123','FREELANCER'),(47,'2026-12-16 08:15:51.725495','ananya@crewova.io','Ananya Roy','demo123','FREELANCER'),(48,'2026-12-16 08:15:51.756317','marcus@crewova.io','Marcus Vance','demo123','FREELANCER'),(49,'2026-12-16 08:15:51.782187','tessa@crewova.io','Tessa Kim','demo123','FREELANCER'),(50,'2026-12-16 08:15:51.804266','ritesh@crewova.io','Ritesh Agarwal','demo123','FREELANCER'),(51,'2026-12-16 08:15:51.822571','lydia@crewova.io','Lydia Vance','demo123','FREELANCER'),(52,'2026-12-16 08:15:51.845016','gaurav@crewova.io','Gaurav Kulkarni','demo123','FREELANCER'),(53,'2026-12-16 08:15:51.871240','sienna@crewova.io','Sienna Brooks','demo123','FREELANCER'),(54,'2026-12-16 08:15:51.903141','devansh@crewova.io','Devansh Kapoor','demo123','FREELANCER'),(55,'2026-12-16 10:01:54.830442','mand@or.com','Alex mandaraa','demo@123','FREELANCER');
/*!40000 ALTER TABLE `user_accounts` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'crewova'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-18 10:04:07
