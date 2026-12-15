package com.crewova.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "freelancer_profiles")
public class FreelancerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", unique = true)
    private UserAccount user;

    @Column(nullable = false)
    private String headline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExperienceLevel experienceLevel;

    private int yearsExperience;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(precision = 10, scale = 2)
    private BigDecimal monthlyRate = new BigDecimal("3500.00");

    @Column(precision = 10, scale = 2)
    private BigDecimal projectRate = new BigDecimal("1400.00");

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentModel preferredBillingModel = PaymentModel.HOURLY;

    private int maxConcurrentTasks = 3;

    private int weeklyCapacityHours = 30;
    private int allocatedHours = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AvailabilityStatus availabilityStatus = AvailabilityStatus.AVAILABLE;

    private double rating = 4.5;
    private int completedTasksCount = 0;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "freelancer_skills", joinColumns = @JoinColumn(name = "freelancer_id"))
    @Column(name = "skill_name")
    private Set<String> skills = new HashSet<>();

    public FreelancerProfile() {}

    public int getRemainingCapacityHours() {
        return Math.max(0, weeklyCapacityHours - allocatedHours);
    }

    public boolean hasSkill(String skill) {
        if (skill == null) return false;
        return skills.stream().anyMatch(s -> s.equalsIgnoreCase(skill.trim()));
    }

    public Long getId() { return id; }
    public UserAccount getUser() { return user; }
    public void setUser(UserAccount user) { this.user = user; }
    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }
    public ExperienceLevel getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(ExperienceLevel experienceLevel) { this.experienceLevel = experienceLevel; }
    public int getYearsExperience() { return yearsExperience; }
    public void setYearsExperience(int yearsExperience) { this.yearsExperience = yearsExperience; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public BigDecimal getMonthlyRate() { return monthlyRate; }
    public void setMonthlyRate(BigDecimal monthlyRate) { this.monthlyRate = monthlyRate; }
    public BigDecimal getProjectRate() { return projectRate; }
    public void setProjectRate(BigDecimal projectRate) { this.projectRate = projectRate; }
    public PaymentModel getPreferredBillingModel() { return preferredBillingModel; }
    public void setPreferredBillingModel(PaymentModel preferredBillingModel) { this.preferredBillingModel = preferredBillingModel; }
    public int getMaxConcurrentTasks() { return maxConcurrentTasks; }
    public void setMaxConcurrentTasks(int maxConcurrentTasks) { this.maxConcurrentTasks = maxConcurrentTasks; }
    public int getWeeklyCapacityHours() { return weeklyCapacityHours; }
    public void setWeeklyCapacityHours(int weeklyCapacityHours) { this.weeklyCapacityHours = weeklyCapacityHours; }
    public int getAllocatedHours() { return allocatedHours; }
    public void setAllocatedHours(int allocatedHours) { this.allocatedHours = allocatedHours; }
    public AvailabilityStatus getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(AvailabilityStatus availabilityStatus) { this.availabilityStatus = availabilityStatus; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public int getCompletedTasksCount() { return completedTasksCount; }
    public void setCompletedTasksCount(int completedTasksCount) { this.completedTasksCount = completedTasksCount; }
    public Set<String> getSkills() { return skills; }
    public void setSkills(Set<String> skills) { this.skills = skills; }
}
