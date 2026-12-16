package com.crewova.controller;

import com.crewova.model.AvailabilityStatus;
import com.crewova.model.FreelancerProfile;
import com.crewova.model.PaymentModel;
import com.crewova.repository.FreelancerProfileRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/freelancers")
@CrossOrigin(origins = "*")
public class FreelancerController {

    private final FreelancerProfileRepository freelancerRepository;

    public FreelancerController(FreelancerProfileRepository freelancerRepository) {
        this.freelancerRepository = freelancerRepository;
    }

    @GetMapping
    public List<FreelancerProfile> listAll() {
        return freelancerRepository.findAll();
    }

    @GetMapping("/by-user/{userId}")
    public ResponseEntity<FreelancerProfile> getByUserId(@PathVariable Long userId) {
        return freelancerRepository.findByUserId(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<FreelancerProfile> updateAvailability(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return freelancerRepository.findById(id).map(fp -> {
            String raw = body.getOrDefault("availabilityStatus", "AVAILABLE").toUpperCase();
            if ("FREE".equals(raw)) raw = "AVAILABLE";
            fp.setAvailabilityStatus(AvailabilityStatus.valueOf(raw));
            return ResponseEntity.ok(freelancerRepository.save(fp));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<FreelancerProfile> updateProfile(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return freelancerRepository.findById(id).map(fp -> {
            if (body.containsKey("headline")) fp.setHeadline((String) body.get("headline"));
            if (body.containsKey("hourlyRate")) fp.setHourlyRate(new BigDecimal(body.get("hourlyRate").toString()));
            if (body.containsKey("monthlyRate")) fp.setMonthlyRate(new BigDecimal(body.get("monthlyRate").toString()));
            if (body.containsKey("projectRate")) fp.setProjectRate(new BigDecimal(body.get("projectRate").toString()));
            if (body.containsKey("preferredBillingModel")) {
                fp.setPreferredBillingModel(PaymentModel.valueOf(body.get("preferredBillingModel").toString().toUpperCase()));
            }
            if (body.containsKey("weeklyCapacityHours")) fp.setWeeklyCapacityHours(((Number) body.get("weeklyCapacityHours")).intValue());
            if (body.containsKey("availabilityStatus")) {
                fp.setAvailabilityStatus(AvailabilityStatus.valueOf(body.get("availabilityStatus").toString().toUpperCase()));
            }
            if (body.containsKey("skills")) {
                @SuppressWarnings("unchecked")
                List<String> skills = (List<String>) body.get("skills");
                fp.setSkills(new HashSet<>(skills));
            }
            return ResponseEntity.ok(freelancerRepository.save(fp));
        }).orElse(ResponseEntity.notFound().build());
    }
}
