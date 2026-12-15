package com.crewova.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "recovery_plans")
public class RecoveryPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(optional = false)
    @JoinColumn(name = "withdrawn_freelancer_id")
    private FreelancerProfile withdrawnFreelancer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecoveryStrategy strategy;

    @Column(nullable = false)
    private String status = "PROPOSED";

    @Column(precision = 12, scale = 2)
    private BigDecimal revisedTotalCost;

    @Column(precision = 12, scale = 2)
    private BigDecimal manualBaselineCost;

    @Column(precision = 12, scale = 2)
    private BigDecimal costSavingsVsManual;

    private LocalDate revisedCompletionDate;
    private LocalDate manualBaselineCompletionDate;
    private int daysSavedVsManual;

    @Column(length = 1500)
    private String summary;

    @Column(columnDefinition = "TEXT")
    private String reassignmentsJson;

    private LocalDateTime createdAt = LocalDateTime.now();

    public RecoveryPlan() {}

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public FreelancerProfile getWithdrawnFreelancer() { return withdrawnFreelancer; }
    public void setWithdrawnFreelancer(FreelancerProfile withdrawnFreelancer) { this.withdrawnFreelancer = withdrawnFreelancer; }
    public RecoveryStrategy getStrategy() { return strategy; }
    public void setStrategy(RecoveryStrategy strategy) { this.strategy = strategy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getRevisedTotalCost() { return revisedTotalCost; }
    public void setRevisedTotalCost(BigDecimal revisedTotalCost) { this.revisedTotalCost = revisedTotalCost; }
    public BigDecimal getManualBaselineCost() { return manualBaselineCost; }
    public void setManualBaselineCost(BigDecimal manualBaselineCost) { this.manualBaselineCost = manualBaselineCost; }
    public BigDecimal getCostSavingsVsManual() { return costSavingsVsManual; }
    public void setCostSavingsVsManual(BigDecimal costSavingsVsManual) { this.costSavingsVsManual = costSavingsVsManual; }
    public LocalDate getRevisedCompletionDate() { return revisedCompletionDate; }
    public void setRevisedCompletionDate(LocalDate revisedCompletionDate) { this.revisedCompletionDate = revisedCompletionDate; }
    public LocalDate getManualBaselineCompletionDate() { return manualBaselineCompletionDate; }
    public void setManualBaselineCompletionDate(LocalDate manualBaselineCompletionDate) { this.manualBaselineCompletionDate = manualBaselineCompletionDate; }
    public int getDaysSavedVsManual() { return daysSavedVsManual; }
    public void setDaysSavedVsManual(int daysSavedVsManual) { this.daysSavedVsManual = daysSavedVsManual; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getReassignmentsJson() { return reassignmentsJson; }
    public void setReassignmentsJson(String reassignmentsJson) { this.reassignmentsJson = reassignmentsJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
