package com.devopshub.backend.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.devopshub.backend.dto.ProjectDTO;
import com.devopshub.backend.service.ProjectProvisioningService;
import com.devopshub.backend.service.ProjectService;

@Tag(name = "Projects", description = "Endpoints for managing DevOps projects and services")
@RequestMapping("/api/projects")
@RestController
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectProvisioningService provisioningService;

    public ProjectController(ProjectService projectService, ProjectProvisioningService provisioningService) {
        this.projectService = projectService;
        this.provisioningService = provisioningService;
    }

    @Operation(summary = "Get all projects", description = "Retrieves a list of all registered DevOps projects. Accessible by USER and ADMIN roles.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "List of projects retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "Forbidden - invalid or missing JWT token")
    })
    @GetMapping()
    public List<ProjectDTO> getAllProject() {
        return projectService.getAllProjectS();
    }

    @Operation(summary = "Create a new project", description = "Registers a new DevOps project and dispatches background resource provisioning. Restricted to ADMIN role only.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Project created successfully"),
        @ApiResponse(responseCode = "400", description = "Validation failure - invalid request payload"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires ADMIN role")
    })
    @PostMapping()
    public String createProject(@Valid @RequestBody ProjectDTO project) {
        projectService.addProject(project);
        // Hand off webhook/CI provisioning to @Async background pool so Tomcat returns immediately
        provisioningService.provisionProjectResourcesAsync(project.getName());
        return "Project created successfully!";
    }

    @Operation(summary = "Create & provision project asynchronously (202 Accepted)",
               description = "Saves project and immediately returns HTTP 202 Accepted while slow resource provisioning runs on @Async worker pool.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "202", description = "Accepted - provisioning dispatched asynchronously"),
        @ApiResponse(responseCode = "400", description = "Validation failure - invalid request payload"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires ADMIN role")
    })
    @PostMapping("/async-provision")
    public ResponseEntity<Map<String, String>> createAndProvisionAsync(@Valid @RequestBody ProjectDTO project) {
        projectService.addProject(project);
        provisioningService.provisionProjectResourcesAsync(project.getName());

        Map<String, String> response = new LinkedHashMap<>();
        response.put("status", "ACCEPTED");
        response.put("project", project.getName());
        response.put("message", "Project registered; background provisioning dispatched asynchronously");
        response.put("handledByHttpThread", Thread.currentThread().getName());

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @Operation(summary = "Run parallel compliance audit (CompletableFuture)",
               description = "Launches Git policy check and container CVE scan concurrently on @Async workers and merges both results.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Parallel compliance audit completed successfully"),
        @ApiResponse(responseCode = "403", description = "Forbidden - invalid or missing JWT token")
    })
    @GetMapping("/{name}/compliance-audit")
    public ResponseEntity<Map<String, String>> runParallelComplianceAudit(@PathVariable("name") String name) {
        // Fan-out: launch both slow checks simultaneously on separate worker threads
        CompletableFuture<String> gitCheckFuture = provisioningService.runGitPolicyCheckAsync(name);
        CompletableFuture<String> cveScanFuture = provisioningService.runVulnerabilityScanAsync(name);

        // Wait for both parallel tasks to finish (~max delay instead of sum of delays)
        CompletableFuture.allOf(gitCheckFuture, cveScanFuture).join();

        Map<String, String> report = new LinkedHashMap<>();
        report.put("project", name);
        report.put("httpThread", Thread.currentThread().getName());
        report.put("gitPolicyCheck", gitCheckFuture.join());
        report.put("vulnerabilityScan", cveScanFuture.join());

        return ResponseEntity.ok(report);
    }

    @Operation(summary = "Delete project by ID", description = "Deletes an existing DevOps project by its ID. Restricted to ADMIN role only.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Project deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Project not found with the specified ID"),
        @ApiResponse(responseCode = "403", description = "Forbidden - requires ADMIN role")
    })
    @DeleteMapping("/{id}")
    public String deleteProject(@PathVariable("id") Long id) {
        projectService.deleteProject(id);
        return "Project deleted successfully";
    }

    @Operation(summary = "Get project by ID", description = "Retrieves a specific DevOps project by its database ID. Accessible by USER and ADMIN roles.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Project retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Project not found with the specified ID"),
        @ApiResponse(responseCode = "403", description = "Forbidden - invalid or missing JWT token")
    })
    @GetMapping("/{id}")
    public ProjectDTO getProjectById(@PathVariable("id") Long id) {
        return projectService.getProjectById(id);
    }
}
