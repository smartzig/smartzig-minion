package com.smartzig.minion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Executor assíncrono com virtual threads para processamento em background
 * (ex.: interações Slack) sem esgotar platform threads.
 */
@Configuration
public class AsyncExecutorConfig {

    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
