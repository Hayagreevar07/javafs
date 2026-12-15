package com.crewova.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "project_templates")
public class ProjectTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;

    @Column(length = 1000)
    private String description;

    private int defaultDurationDays = 21;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("orderIndex ASC")
    private List<TemplateTask> tasks = new ArrayList<>();

    public ProjectTemplate() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getDefaultDurationDays() { return defaultDurationDays; }
    public void setDefaultDurationDays(int defaultDurationDays) { this.defaultDurationDays = defaultDurationDays; }
    public List<TemplateTask> getTasks() { return tasks; }
    public void setTasks(List<TemplateTask> tasks) { this.tasks = tasks; }
}
