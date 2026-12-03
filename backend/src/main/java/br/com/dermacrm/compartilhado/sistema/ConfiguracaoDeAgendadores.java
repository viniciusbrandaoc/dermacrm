package br.com.dermacrm.compartilhado.sistema;

import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Trava das tarefas agendadas no Postgres (tabela {@code shedlock}): com várias instâncias da API,
 * cada tarefa roda em uma só. Use {@code @SchedulerLock} em toda tarefa nova.
 */
@Configuration
@EnableSchedulerLock(interceptMode = EnableSchedulerLock.InterceptMode.PROXY_METHOD, defaultLockAtMostFor = "PT4M")
class ConfiguracaoDeAgendadores {

    @Bean
    LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder().withJdbcTemplate(
                new JdbcTemplate(dataSource)).usingDbTime().build());
    }
}
