package com.crewova.repository;

import com.crewova.model.ApplicationStatus;
import com.crewova.model.ProjectApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProjectApplicationRepository extends JpaRepository<ProjectApplication, Long> {
    List<ProjectApplication> findByProjectIdOrderByAppliedAtDesc(Long projectId);
    List<ProjectApplication> findByApplicantIdOrderByAppliedAtDesc(Long applicantId);
    boolean existsByProjectIdAndApplicantIdAndStatus(Long projectId, Long applicantId, ApplicationStatus status);
}
