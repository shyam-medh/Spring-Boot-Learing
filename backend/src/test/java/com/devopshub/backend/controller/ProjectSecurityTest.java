package com.devopshub.backend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.devopshub.backend.config.SecurityConfig;
import com.devopshub.backend.security.JwtAuthenticationFilter;
import com.devopshub.backend.security.JwtUtil;
import com.devopshub.backend.service.CustomUserDetailsService;
import com.devopshub.backend.service.ProjectProvisioningService;
import com.devopshub.backend.service.ProjectService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.http.MediaType;

/**
 * Phase 7.3: Spring Security Integration Testing
 * Verifies that the security rules in SecurityConfig are enforced over HTTP:
 * 1. Anonymous visitor -> 403 Forbidden
 * 2. Regular USER -> 403 Forbidden (Blocked from admin endpoints)
 * 3. ADMIN -> 200 OK (Allowed through)
 */
@WebMvcTest(ProjectController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class}) // Load our real SecurityConfig rules!
class ProjectSecurityTest {

    @Autowired
    private MockMvc mockMvc; // Fake Postman

    @MockitoBean
    private ProjectService projectService; // Fake Chef

    @MockitoBean
    private ProjectProvisioningService provisioningService; // Fake Async Barista

    // Dummy dependencies for JwtAuthenticationFilter
    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    // TEST 1: Stranger with NO badge -> Blocked with 403 Forbidden!
    @Test
    void shouldRejectAnonymousUser_WhenDeletingProject() throws Exception {
        mockMvc.perform(delete("/api/projects/1").with(csrf()))
                .andExpect(status().isForbidden());
    }

    // TEST 2: Regular USER badge -> Blocked with 403 Forbidden!
    @Test
    void shouldRejectRegularUser_WhenDeletingProject() throws Exception {
        mockMvc.perform(delete("/api/projects/1")
                        .with(user("shyam").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    // TEST 3: ADMIN badge -> Allowed through with 200 OK!
    @Test
    void shouldAllowAdmin_WhenDeletingProject() throws Exception {
        doNothing().when(projectService).deleteProject(1L);

        mockMvc.perform(delete("/api/projects/1")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    // TEST 4: Regular USER blocked from POST /api/projects/async-provision -> 403 Forbidden
    @Test
    void shouldRejectRegularUser_WhenTriggeringAsyncProvision() throws Exception {
        mockMvc.perform(post("/api/projects/async-provision")
                        .with(user("shyam").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demo\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isForbidden());
    }

    // TEST 5: ADMIN allowed on POST /api/projects/async-provision -> 202 Accepted
    @Test
    void shouldAllowAdmin_WhenTriggeringAsyncProvision() throws Exception {
        doNothing().when(projectService).addProject(any());
        doNothing().when(provisioningService).provisionProjectResourcesAsync("Demo");

        mockMvc.perform(post("/api/projects/async-provision")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demo\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isAccepted());
    }
}
