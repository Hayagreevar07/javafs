package com.crewova.repository;

import com.crewova.model.AvailabilityStatus;
import com.crewova.model.FreelancerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FreelancerProfileRepository extends JpaRepository<FreelancerProfile, Long> {
    Optional<FreelancerProfile> findByUserId(Long userId);
    List<FreelancerProfile> findByAvailabilityStatusNot(AvailabilityStatus status);
}
