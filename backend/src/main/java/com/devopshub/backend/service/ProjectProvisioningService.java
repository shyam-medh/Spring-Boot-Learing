package com.devopshub.backend.service;

import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Phase 10: Asynchronous Background Provisioning Service
 *
 * Kept intentionally as a SEPARATE @Service bean from callers (such as ProjectController)
 * to avoid the Spring Self-Invocation Trap—ensuring all calls pass through Spring's proxy wrapper
 * and dispatch onto the "DevOpsHub-Async-" thread pool.
 */
@Service
public class ProjectProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(ProjectProvisioningService.class);

    private final long simulatedDelayMs;

    public ProjectProvisioningService(@Value("${devopshub.async.simulated-delay-ms:150}") long simulatedDelayMs) {
        this.simulatedDelayMs = simulatedDelayMs;
    }

    /**
     * Pattern A (Fire-and-Forget): Provisions webhooks and CI runners in the background.
     * Caller does not wait for completion and receives an immediate HTTP response.
     */
    @Async("taskExecutor")
    public void provisionProjectResourcesAsync(String projectName) {
        String workerThread = Thread.currentThread().getName();
        log.info("[ASYNC START] Provisioning Git webhooks & CI pipeline for '{}' on thread [{}]",
                projectName, workerThread);

        simulateExternalIo("provisioning resources for " + projectName);

        log.info("[ASYNC DONE] Completed background provisioning for '{}' on thread [{}]",
                projectName, workerThread);
    }

    /**
     * Pattern B (Parallel Fan-Out): Evaluates repository branch-protection policies asynchronously
     * and returns a CompletableFuture result that can be merged alongside sibling tasks.
     */
    @Async("taskExecutor")
    public CompletableFuture<String> runGitPolicyCheckAsync(String projectName) {
        String workerThread = Thread.currentThread().getName();
        log.info("[ASYNC AUDIT] Running Git policy check for '{}' on thread [{}]",
                projectName, workerThread);

        simulateExternalIo("Git policy check for " + projectName);

        return CompletableFuture.completedFuture(
                "Git Branch Protection [PASSED] for '" + projectName + "' (executed on " + workerThread + ")"
        );
    }

    /**
     * Pattern B (Parallel Fan-Out): Runs a simulated container vulnerability scan concurrently
     * on the background worker pool.
     */
    @Async("taskExecutor")
    public CompletableFuture<String> runVulnerabilityScanAsync(String projectName) {
        String workerThread = Thread.currentThread().getName();
        log.info("[ASYNC SCAN] Running container CVE scan for '{}' on thread [{}]",
                projectName, workerThread);

        simulateExternalIo("CVE scan for " + projectName);

        return CompletableFuture.completedFuture(
                "Container CVE Scan [0 Critical] for '" + projectName + "' (executed on " + workerThread + ")"
        );
    }

    /**
     * Shared helper simulating non-CPU network/external API latency while preserving interrupt flags.
     */
    private void simulateExternalIo(String operationDescription) {
        if (simulatedDelayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(simulatedDelayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Async operation '{}' was interrupted", operationDescription);
        }
    }
}
