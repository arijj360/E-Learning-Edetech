package com.edetech.recordservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configuration du pool de threads dédié à la transcription asynchrone.
 *
 * <p>Paramètres du pool :</p>
 * <ul>
 *   <li><strong>corePoolSize = 2</strong> — 2 transcriptions en parallèle en permanence</li>
 *   <li><strong>maxPoolSize = 4</strong> — jusqu'à 4 en cas de pic de charge</li>
 *   <li><strong>queueCapacity = 50</strong> — file d'attente avant rejet</li>
 * </ul>
 *
 * <p>En production, externalisez ces valeurs dans {@code application.yml} sous
 * {@code recording.transcription.pool.*}.</p>
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "transcriptionExecutor")
    Executor transcriptionExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("transcription-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
