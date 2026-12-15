package com.crewova.dto;

import com.crewova.model.Project;
import com.crewova.model.ProjectTask;
import com.crewova.model.RecoveryPlan;
import java.util.List;

public class ProjectDetailResponse {
    private Project project;
    private List<ProjectTask> tasks;
    private List<RecoveryPlan> recoveryPlans;
    private int spofTaskCount;
    private int beginnerTaskCount;

    public ProjectDetailResponse(Project project, List<ProjectTask> tasks, List<RecoveryPlan> recoveryPlans, int spofTaskCount, int beginnerTaskCount) {
        this.project = project;
        this.tasks = tasks;
        this.recoveryPlans = recoveryPlans;
        this.spofTaskCount = spofTaskCount;
        this.beginnerTaskCount = beginnerTaskCount;
    }

    public Project getProject() { return project; }
    public List<ProjectTask> getTasks() { return tasks; }
    public List<RecoveryPlan> getRecoveryPlans() { return recoveryPlans; }
    public int getSpofTaskCount() { return spofTaskCount; }
    public int getBeginnerTaskCount() { return beginnerTaskCount; }
}
