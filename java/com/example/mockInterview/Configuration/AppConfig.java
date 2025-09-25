package com.example.mockInterview.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for the Spring application.
 * This class defines and provides beans for dependency injection.
 */
@Configuration
public class AppConfig {

    /**
     * Defines a bean for a fixed-size thread pool.
     * This ExecutorService is used to manage threads for concurrent tasks.
     * The pool size is set to the number of available CPU processors.
     *
     * @return The ExecutorService bean.
     */
    @Bean
    public ExecutorService executorService() {
        // A common starting point is to use the number of available processors
        // to optimize for parallel execution.
        int poolSize = Runtime.getRuntime().availableProcessors();
        return Executors.newFixedThreadPool(poolSize);
    }
}
