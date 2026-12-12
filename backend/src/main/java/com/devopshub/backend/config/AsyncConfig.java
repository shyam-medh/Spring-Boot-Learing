package com.devopshub.backend.config;

import java.util.Map;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Phase 10: Asynchronous Execution Configuration
 *
 * Configures a bounded ThreadPoolTaskExecutor ("Barista Worker Pool") so slow background work
 * never blocks Tomcat HTTP threads ("Cashiers"). Also configures:
 * 1. A TaskDecorator to copy SLF4J MDC context (requestId) across thread boundaries.
 * 2. An AsyncUncaughtExceptionHandler so exceptions thrown by 'void' @Async methods are logged safely.
 */
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    private static final Logger log = LoggerFactory.getLogger(AsyncConfig.class);

    @Bean(name = "taskExecutor")
    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Scaling order in Java: Core Threads (3) -> Queue (25) -> Extra Threads up to Max (10)
        executor.setCorePoolSize(3);
        executor.setQueueCapacity(25);
        executor.setMaxPoolSize(10);
        executor.setThreadNamePrefix("DevOpsHub-Async-");

        // Graceful shutdown: wait briefly for active background tasks before terminating JVM
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);

        // Preserve SLF4J MDC (ThreadLocal) context across thread boundaries
        executor.setTaskDecorator(mdcPreservingDecorator());
        executor.initialize();
        return executor;
    }

    /**
     * Copies the caller thread's MDC context map into the async worker thread before execution
     * and clears it in 'finally' so pooled worker threads never leak stale context.
     */
    private TaskDecorator mdcPreservingDecorator() {
        return runnable -> {
            Map<String, String> callerMdcContext = MDC.getCopyOfContextMap();
            return () -> {
                try {
                    if (callerMdcContext != null) {
                        MDC.setContextMap(callerMdcContext);
                    }
                    runnable.run();
                } finally {
                    MDC.clear();
                }
            };
        };
    }

    /**
     * Captures uncaught exceptions from fire-and-forget ('void') @Async methods
     * since the original HTTP thread has already returned and @RestControllerAdvice cannot catch them.
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (throwable, method, params) ->
            log.error("Unhandled @Async exception in method '{}' with params {}: {}",
                method.getName(), params, throwable.getMessage(), throwable);
    }
}
