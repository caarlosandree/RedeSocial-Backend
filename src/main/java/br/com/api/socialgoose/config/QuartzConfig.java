package br.com.api.socialgoose.config;

import br.com.api.socialgoose.modules.messaging.infrastructure.AuditReconciliationJob;
import br.com.api.socialgoose.modules.messaging.infrastructure.TokenCleanupJob;
import org.quartz.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "spring.quartz.enabled", havingValue = "true", matchIfMissing = true)
public class QuartzConfig {

    @Bean
    public JobDetail tokenCleanupJobDetail() {
        return JobBuilder.newJob(TokenCleanupJob.class)
            .withIdentity("tokenCleanupJob", "maintenance")
            .storeDurably()
            .build();
    }

    @Bean
    public Trigger tokenCleanupTrigger() {
        return TriggerBuilder.newTrigger()
            .forJob(tokenCleanupJobDetail())
            .withIdentity("tokenCleanupTrigger", "maintenance")
            .withSchedule(CronScheduleBuilder.cronSchedule("0 0 3 * * ?")) // Daily at 3 AM
            .build();
    }

    @Bean
    public JobDetail auditReconciliationJobDetail() {
        return JobBuilder.newJob(AuditReconciliationJob.class)
            .withIdentity("auditReconciliationJob", "maintenance")
            .storeDurably()
            .build();
    }

    @Bean
    public Trigger auditReconciliationTrigger() {
        return TriggerBuilder.newTrigger()
            .forJob(auditReconciliationJobDetail())
            .withIdentity("auditReconciliationTrigger", "maintenance")
            .withSchedule(CronScheduleBuilder.cronSchedule("0 0 2 * * ?")) // Daily at 2 AM
            .build();
    }
}
