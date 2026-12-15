package com.crewova.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "template_tasks")
public class TemplateTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "template_id")
    @JsonIgnore
    private ProjectTemplate template;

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

    private boolean beginnerFriendly;
    private Integer dependsOnOrderIndex;
    private int orderIndex;

    public TemplateTask() {}

    public Long getId() { return id; }
    public ProjectTemplate getTemplate() { return template; }
    public void setTemplate(ProjectTemplate template) { this.template = template; }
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
    public boolean isBeginnerFriendly() { return beginnerFriendly; }
    public void setBeginnerFriendly(boolean beginnerFriendly) { this.beginnerFriendly = beginnerFriendly; }
    public Integer getDependsOnOrderIndex() { return dependsOnOrderIndex; }
    public void setDependsOnOrderIndex(Integer dependsOnOrderIndex) { this.dependsOnOrderIndex = dependsOnOrderIndex; }
    public int getOrderIndex() { return orderIndex; }
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
}
