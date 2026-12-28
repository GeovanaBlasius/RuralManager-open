package br.com.ruralmanager.suporte;

import br.com.ruralmanager.email.EmailServico;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Depois que o chamado e salvo: cria a issue publica, ou, se for sensivel, manda um aviso privado
 * por e-mail (so o numero do chamado, sem o texto nem o contato de quem abriu).
 */
@Component
public class OuvinteDeChamados {

    private final PublicadorDeIssues publicador;
    private final EmailServico email;
    private final String avisoEmail;

    public OuvinteDeChamados(PublicadorDeIssues publicador, EmailServico email, PropriedadesGithub props) {
        this.publicador = publicador;
        this.email = email;
        this.avisoEmail = props.avisoEmail() == null ? "" : props.avisoEmail().trim();
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoCriar(ChamadoCriado evento) {
        if (evento.sensivel()) {
            if (!avisoEmail.isBlank() && email.disponivel()) {
                email.enviar(avisoEmail, "Chamado de seguranca no RuralManager",
                        "<p>Chegou o chamado #" + evento.chamadoId() + ", marcado como de seguranca ou de dados "
                                + "pessoais. Ele nao foi para o GitHub.</p><p>Veja no painel de suporte.</p>");
            }
            return;
        }
        publicador.publicar(evento.chamadoId());
    }
}
