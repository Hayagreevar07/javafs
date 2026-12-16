package com.crewova.controller;

import com.crewova.model.*;
import com.crewova.repository.FreelancerProfileRepository;
import com.crewova.repository.UserAccountRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserAccountRepository userRepository;
    private final FreelancerProfileRepository freelancerRepository;

    public AuthController(UserAccountRepository userRepository,
                          FreelancerProfileRepository freelancerRepository) {
        this.userRepository = userRepository;
        this.freelancerRepository = freelancerRepository;
    }

    @GetMapping("/users")
    public List<Map<String, Object>> listUsers() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (UserAccount u : userRepository.findAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("name", u.getName());
            m.put("email", u.getEmail());
            m.put("role", u.getRole());
            freelancerRepository.findByUserId(u.getId())
                    .ifPresent(fp -> m.put("freelancerProfileId", fp.getId()));
            result.add(m);
        }
        return result;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String email = (String) body.get("email");
        String password = (String) body.getOrDefault("password", "crewova123");
        UserRole role = UserRole.valueOf(((String) body.getOrDefault("role", "CLIENT")).toUpperCase());

        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));
        }

        UserAccount user = userRepository.save(new UserAccount(name, email, password, role));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", user.getId());
        response.put("name", user.getName());
        response.put("email", user.getEmail());
        response.put("role", user.getRole());

        if (role == UserRole.FREELANCER) {
            FreelancerProfile fp = new FreelancerProfile();
            fp.setUser(user);
            fp.setHeadline((String) body.getOrDefault("headline", "Full-Stack Freelancer"));
            fp.setExperienceLevel(ExperienceLevel.valueOf(
                    ((String) body.getOrDefault("experienceLevel", "BEGINNER")).toUpperCase()));
            fp.setYearsExperience(((Number) body.getOrDefault("yearsExperience", 1)).intValue());
            fp.setHourlyRate(new BigDecimal(body.getOrDefault("hourlyRate", 25).toString()));
            fp.setMonthlyRate(new BigDecimal(body.getOrDefault("monthlyRate", 3200).toString()));
            fp.setProjectRate(new BigDecimal(body.getOrDefault("projectRate", 1200).toString()));
            fp.setPreferredBillingModel(PaymentModel.valueOf(
                    ((String) body.getOrDefault("preferredBillingModel", "HOURLY")).toUpperCase()));
            fp.setWeeklyCapacityHours(((Number) body.getOrDefault("weeklyCapacityHours", 30)).intValue());
            fp.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
            @SuppressWarnings("unchecked")
            List<String> skills = (List<String>) body.getOrDefault("skills", List.of("Java", "HTML/CSS"));
            fp.setSkills(new HashSet<>(skills));
            fp = freelancerRepository.save(fp);
            response.put("freelancerProfileId", fp.getId());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");
        String portal = body.get("portal"); // optional: COMPANY or EMPLOYEE
        Optional<UserAccount> opt = userRepository.findByEmailIgnoreCase(email);
        if (opt.isEmpty() || !opt.get().getPassword().equals(password)) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password"));
        }
        UserAccount u = opt.get();
        if ("COMPANY".equalsIgnoreCase(portal) && u.getRole() == UserRole.FREELANCER) {
            return ResponseEntity.status(403).body(Map.of("error", "This is an Employee account. Please use the Employee Login portal."));
        }
        if ("EMPLOYEE".equalsIgnoreCase(portal) && u.getRole() != UserRole.FREELANCER) {
            return ResponseEntity.status(403).body(Map.of("error", "This is a Company/Client account. Please use the Company Login portal."));
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", u.getId());
        res.put("name", u.getName());
        res.put("email", u.getEmail());
        res.put("role", u.getRole());
        freelancerRepository.findByUserId(u.getId())
                .ifPresent(fp -> res.put("freelancerProfileId", fp.getId()));
        return ResponseEntity.ok(res);
    }
}
