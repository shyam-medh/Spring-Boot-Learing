package com.devopshub.backend.config;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.devopshub.backend.service.ProjectProvisioningService;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Phase 10: Real Spring Proxy & ThreadPoolTaskExecutor Verification Test
 *
 * Boots AsyncConfig + ProjectProvisioningService (without requiring HTTP or DB layers)
 * to prove:
 * 1. @Async runs genuinely on a background worker thread prefixed "DevOpsHub-Async-" (not "main").
 * 2. CompletableFuture.allOf() executes sibling tasks in parallel.
 * 3. TaskDecorator preserves SLF4J MDC context across thread boundaries.
 * 4. AsyncUncaughtExceptionHandler is registered for 'void' @Async methods.
 */
@SpringBootTest(
    classes = {AsyncConfig.class, ProjectProvisioningService.class},
    properties = "devopshub.async.simulated-delay-ms=20"
)
class AsyncExecutionTest {

    @Autowired
    private ProjectProvisioningService provisioningService;

    @Autowired
    private AsyncConfig asyncConfig;

    @Autowired
    @Qualifier("taskExecutor")
    private ThreadPoolTaskExecutor taskExecutor;

    @AfterEach
    void cleanMdc() {
        MDC.clear();
    }

    @Test
    void shouldExecuteOnAsyncWorkerThread_AndNotMainCallerThread() {
        // GIVEN: Caller is executing on the JUnit test thread (e.g. "main")
        String callerThread = Thread.currentThread().getName();

        // WHEN: Invoking both @Async methods concurrently through the Spring proxy
        CompletableFuture<String> gitFuture = provisioningService.runGitPolicyCheckAsync("devopshub");
        CompletableFuture<String> cveFuture = provisioningService.runVulnerabilityScanAsync("devopshub");

        CompletableFuture.allOf(gitFuture, cveFuture).join();
        String gitResult = gitFuture.join();
        String cveResult = cveFuture.join();

        // THEN: Both tasks ran on the bounded DevOpsHub-Async- pool, off the caller thread
        assertThat(gitResult)
                .contains("Git Branch Protection [PASSED]")
                .contains("DevOpsHub-Async-")
                .doesNotContain(callerThread);

        assertThat(cveResult)
                .contains("Container CVE Scan [0 Critical]")
                .contains("DevOpsHub-Async-")
                .doesNotContain(callerThread);
    }

    @Test
    void shouldPropagateMdcContextAcrossThreads_ViaTaskDecorator() throws Exception {
        // GIVEN: Caller thread carries an MDC requestId (like CorrelationIdFilter sets in Phase 9)
        MDC.put("requestId", "trace-async-9041");
        AtomicReference<String> capturedWorkerThreadMdc = new AtomicReference<>();
        AtomicReference<String> capturedWorkerThreadName = new AtomicReference<>();

        // WHEN: Submitting work to the Spring-managed taskExecutor (do not shut down Spring bean)
        taskExecutor.submit(() -> {
            capturedWorkerThreadName.set(Thread.currentThread().getName());
            capturedWorkerThreadMdc.set(MDC.get("requestId"));
        }).get();

        // THEN: Background worker thread inherited the exact correlation ID!
        assertThat(capturedWorkerThreadName.get()).startsWith("DevOpsHub-Async-");
        assertThat(capturedWorkerThreadMdc.get()).isEqualTo("trace-async-9041");
    }

    @Test
    void shouldConfigureBoundedPoolProperties_AndUncaughtExceptionHandler() {
        assertThat(taskExecutor.getCorePoolSize()).isEqualTo(3);
        assertThat(taskExecutor.getMaxPoolSize()).isEqualTo(10);
        assertThat(taskExecutor.getQueueCapacity()).isEqualTo(25);
        assertThat(asyncConfig.getAsyncUncaughtExceptionHandler()).isNotNull();
    }
}
