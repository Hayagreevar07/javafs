package com.crewova.repository;

import com.crewova.model.ProjectTask;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProjectTaskRepository extends JpaRepository<ProjectTask, Long> {
    List<ProjectTask> findByProjectIdOrderByOrderIndexAsc(Long projectId);
    List<ProjectTask> findByAssignedFreelancerIdOrderByIdAsc(Long freelancerId);
}
