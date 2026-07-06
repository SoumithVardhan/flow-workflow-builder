package com.flow.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class AsyncConfig implements AsyncConfigurer {

    @Value("${app.async.core-pool-size:5}")
    private int corePoolSize;

    @Value("${app.async.max-pool-size:20}")
    private int maxPoolSize;

    @Value("${app.async.queue-capacity:200}")
    private int queueCapacity;

    @Value("${app.async.thread-name-prefix:workflow-exec-}")
    private String threadNamePrefix;

    @PostConstruct
    public void validateConfig() {
        if (corePoolSize <= 0) {
            throw new IllegalStateException(
                    "Invalid app.async.core-pool-size: " + corePoolSize + ". It must be greater than 0.");
        }
        if (maxPoolSize < corePoolSize) {
            throw new IllegalStateException(
                    "Invalid app.async.max-pool-size: " + maxPoolSize
                            + ". It must be greater than or equal to app.async.core-pool-size: " + corePoolSize + ".");
        }
        if (queueCapacity < 0) {
            throw new IllegalStateException(
                    "Invalid app.async.queue-capacity: " + queueCapacity + ". It must not be negative.");
        }
    }

    @Bean(name = "workflowExecutor")
    public Executor workflowExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix(threadNamePrefix);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }

    @Override
    public Executor getAsyncExecutor() {
        return workflowExecutor();
    }
}
