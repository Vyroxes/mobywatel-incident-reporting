package pl.mobywatel.incidentreporting.shared.infrastructure;

import static pl.mobywatel.incidentreporting.shared.infrastructure.Executors.LOOKUP;
import static pl.mobywatel.incidentreporting.shared.infrastructure.Executors.ROUTING;

import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.boot.task.ThreadPoolTaskExecutorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Slf4j
@EnableAsync
@EnableScheduling
@Configuration
class AsyncConfig implements AsyncConfigurer {

    private static final String ASYNC_FAILED_LOG = "Async task {} failed";
    private static final Duration SHUTDOWN_GRACE = Duration.ofSeconds(10);

    @Bean(ROUTING)
    ThreadPoolTaskExecutor routingExecutor() {
        return executor("routing-", 4, 16, 200);
    }

    @Bean(LOOKUP)
    ThreadPoolTaskExecutor lookupExecutor() {
        return executor("lookup-", 8, 32, 200);
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) -> log.error(ASYNC_FAILED_LOG, method.getName(), ex);
    }

    private static ThreadPoolTaskExecutor executor(String prefix, int core, int max, int queue) {
        return new ThreadPoolTaskExecutorBuilder()
                .threadNamePrefix(prefix).corePoolSize(core).maxPoolSize(max).queueCapacity(queue)
                .awaitTermination(true).awaitTerminationPeriod(SHUTDOWN_GRACE)
                .build();
    }
}