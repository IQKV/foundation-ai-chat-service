package com.iqkv.foundation.aichatservice.infrastructure.config;

import javax.sql.DataSource;

import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Wires ShedLock to its JDBC provider backed by the {@code public.shedlock} table.
 *
 * <p>The table is created by the Liquibase migration
 * {@code db/changelog/system/20261013115316-initial-schema.xml}.
 *
 * <p>{@code usingDbTime()} ensures lock expiry is evaluated using the database clock,
 * which prevents split-brain issues on hosts with clock skew.
 *
 * <p>To add a scheduled job protected by ShedLock:
 * <pre>{@code
 * @Scheduled(cron = "0 0 * * * *")
 * @SchedulerLock(name = "myJob", lockAtMostFor = "PT10M", lockAtLeastFor = "PT5M")
 * public void myJob() { ... }
 * }</pre>
 */
@Configuration
public class ShedLockConfig {

  @Bean
  public JdbcTemplateLockProvider lockProvider(final DataSource dataSource) {
    return new JdbcTemplateLockProvider(
        JdbcTemplateLockProvider.Configuration.builder()
            .withJdbcTemplate(new JdbcTemplate(dataSource))
            .usingDbTime()
            .build()
    );
  }
}
