package com.crewova.controller;

import com.crewova.model.ProjectTemplate;
import com.crewova.repository.ProjectTemplateRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/templates")
@CrossOrigin(origins = "*")
public class TemplateController {

    private final ProjectTemplateRepository templateRepository;

    public TemplateController(ProjectTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @GetMapping
    public List<ProjectTemplate> listTemplates() {
        return templateRepository.findAll();
    }
}
