package com.crewova.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "project_tasks")
public class ProjectTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    @Column(nullable = false)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private String requiredSkill;

    private int estimatedHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskLevel taskLevel = TaskLevel.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskCapacitySize capacitySize = TaskCapacitySize.MEDIUM;

    @Column(precision = 10, scale = 2)
    private BigDecimal estimatedCost;

    private boolean beginnerFriendly;
    private Long dependsOnTaskId;

    @ManyToOne
    @JoinColumn(name = "freelancer_id")
    private FreelancerProfile assignedFreelancer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status = TaskStatus.UNASSIGNED;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberApprovalStatus memberApprovalStatus = MemberApprovalStatus.PENDING_MEMBER;

    private int progressPercent = 0;

    @Column(length = 1000)
    private String deliverableNotes;

    @Column(length = 1000)
    private String clientFeedback;

    private Integer clientRating;
    private boolean singlePointOfFailure = false;
    private int orderIndex;

    public ProjectTask() {}

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRequiredSkill() { return requiredSkill; }
    public void setRequiredSkill(String requiredSkill) { this.requiredSkill = requiredSkill; }
    public int getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(int estimatedHours) { this.estimatedHours = estimatedHours; }
    public TaskLevel getTaskLevel() { return taskLevel; }
    public void setTaskLevel(TaskLevel taskLevel) { this.taskLevel = taskLevel; }
    public TaskCapacitySize getCapacitySize() { return capacitySize; }
    public void setCapacitySize(TaskCapacitySize capacitySize) { this.capacitySize = capacitySize; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public void setEstimatedCost(BigDecimal estimatedCost) { this.estimatedCost = estimatedCost; }
    public boolean isBeginnerFriendly() { return beginnerFriendly; }
    public void setBeginnerFriendly(boolean beginnerFriendly) { this.beginnerFriendly = beginnerFriendly; }
    public Long getDependsOnTaskId() { return dependsOnTaskId; }
    public void setDependsOnTaskId(Long dependsOnTaskId) { this.dependsOnTaskId = dependsOnTaskId; }
    public FreelancerProfile getAssignedFreelancer() { return assignedFreelancer; }
    public void setAssignedFreelancer(FreelancerProfile assignedFreelancer) { this.assignedFreelancer = assignedFreelancer; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public MemberApprovalStatus getMemberApprovalStatus() { return memberApprovalStatus; }
    public void setMemberApprovalStatus(MemberApprovalStatus memberApprovalStatus) { this.memberApprovalStatus = memberApprovalStatus; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public String getDeliverableNotes() { return deliverableNotes; }
    public void setDeliverableNotes(String deliverableNotes) { this.deliverableNotes = deliverableNotes; }
    public String getClientFeedback() { return clientFeedback; }
    public void setClientFeedback(String clientFeedback) { this.clientFeedback = clientFeedback; }
    public Integer getClientRating() { return clientRating; }
    public void setClientRating(Integer clientRating) { this.clientRating = clientRating; }
    public boolean isSinglePointOfFailure() { return singlePointOfFailure; }
    public void setSinglePointOfFailure(boolean singlePointOfFailure) { this.singlePointOfFailure = singlePointOfFailure; }
    public int getOrderIndex() { return orderIndex; }
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
}
