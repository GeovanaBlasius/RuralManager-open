package br.com.ruralmanager.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga as tarefas agendadas (limpeza diaria de cadastros nao confirmados). Desligada nos testes. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "rm.agendamento.habilitado", havingValue = "true", matchIfMissing = true)
public class AgendamentoConfig {
}
