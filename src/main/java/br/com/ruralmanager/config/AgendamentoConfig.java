package br.com.ruralmanager.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Liga as tarefas agendadas (limpeza de cadastros nao confirmados, reenvio de issues pendentes) e o
 * envio assincrono das issues depois que um chamado e salvo. Desligada nos testes: la tudo roda na
 * hora, na mesma thread, e fica previsivel.
 */
@Configuration
@EnableScheduling
@EnableAsync
@ConditionalOnProperty(name = "rm.agendamento.habilitado", havingValue = "true", matchIfMissing = true)
public class AgendamentoConfig {
}
