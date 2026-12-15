package com.crewova.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class CreateProjectRequest {
    private Long clientId;
    private String title;
    private String description;
    private Long templateId;
    private List<String> requiredSkills;
    private BigDecimal budget;
    private LocalDate deadline;
    private String paymentModel;

    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }
    public List<String> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }
    public BigDecimal getBudget() { return budget; }
    public void setBudget(BigDecimal budget) { this.budget = budget; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getPaymentModel() { return paymentModel; }
    public void setPaymentModel(String paymentModel) { this.paymentModel = paymentModel; }
}
