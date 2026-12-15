package com.crewova.dto;

import java.math.BigDecimal;

public class RecoveryReassignmentItem {
    private Long taskId;
    private String taskTitle;
    private String requiredSkill;
    private int estimatedHours;
    private int currentProgressPercent;
    private String fromFreelancerName;
    private Long toFreelancerId;
    private String toFreelancerName;
    private String assignmentType; // INTERNAL_TEAM or EXTERNAL_REPLACEMENT
    private BigDecimal toHourlyRate;
    private BigDecimal newTaskCost;
    private int downstreamAffectedCount;
    private String strategyNote;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }
    public String getTaskTitle() { return taskTitle; }
    public void setTaskTitle(String taskTitle) { this.taskTitle = taskTitle; }
    public String getRequiredSkill() { return requiredSkill; }
    public void setRequiredSkill(String requiredSkill) { this.requiredSkill = requiredSkill; }
    public int getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(int estimatedHours) { this.estimatedHours = estimatedHours; }
    public int getCurrentProgressPercent() { return currentProgressPercent; }
    public void setCurrentProgressPercent(int currentProgressPercent) { this.currentProgressPercent = currentProgressPercent; }
    public String getFromFreelancerName() { return fromFreelancerName; }
    public void setFromFreelancerName(String fromFreelancerName) { this.fromFreelancerName = fromFreelancerName; }
    public Long getToFreelancerId() { return toFreelancerId; }
    public void setToFreelancerId(Long toFreelancerId) { this.toFreelancerId = toFreelancerId; }
    public String getToFreelancerName() { return toFreelancerName; }
    public void setToFreelancerName(String toFreelancerName) { this.toFreelancerName = toFreelancerName; }
    public String getAssignmentType() { return assignmentType; }
    public void setAssignmentType(String assignmentType) { this.assignmentType = assignmentType; }
    public BigDecimal getToHourlyRate() { return toHourlyRate; }
    public void setToHourlyRate(BigDecimal toHourlyRate) { this.toHourlyRate = toHourlyRate; }
    public BigDecimal getNewTaskCost() { return newTaskCost; }
    public void setNewTaskCost(BigDecimal newTaskCost) { this.newTaskCost = newTaskCost; }
    public int getDownstreamAffectedCount() { return downstreamAffectedCount; }
    public void setDownstreamAffectedCount(int downstreamAffectedCount) { this.downstreamAffectedCount = downstreamAffectedCount; }
    public String getStrategyNote() { return strategyNote; }
    public void setStrategyNote(String strategyNote) { this.strategyNote = strategyNote; }
}
