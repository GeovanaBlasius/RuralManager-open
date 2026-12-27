package br.com.ruralmanager.email;

import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * Envio de e-mail transacional (codigo de verificacao do cadastro e recuperacao de senha).
 *
 * Quem chama precisa saber se o e-mail saiu de verdade: {@link #disponivel()} diz se ha algum jeito de
 * enviar configurado e {@link #enviar} devolve true so quando o provedor aceitou a mensagem. Os detalhes
 * de uma falha ficam no log, nunca na resposta ao cliente.
 *
 * Provedores: Brevo (RM_BREVO_API_KEY) ou Resend (RM_RESEND_API_KEY). Com RM_EMAIL_PROVEDOR vazio, o
 * Brevo tem preferencia quando esta configurado. SMTP nao e usado: o plano gratuito do Render bloqueia
 * as portas de SMTP. Passo a passo em docs/EMAIL.md.
 */
@Service
@EnableConfigurationProperties(PropriedadesEmail.class)
public class EmailServico {

    private static final Logger log = LoggerFactory.getLogger(EmailServico.class);
    static final String REMETENTE_PADRAO = "RuralManager <onboarding@resend.dev>";

    private final Transporte transporte;

    public EmailServico(PropriedadesEmail props) {
        this.transporte = escolher(props).orElse(null);
        if (transporte == null) {
            log.warn("Nenhum envio de e-mail configurado (Brevo ou Resend): cadastro com verificacao e "
                    + "recuperacao de senha ficam indisponiveis. Veja docs/EMAIL.md.");
        } else {
            log.info("E-mails transacionais saem por: {}", transporte.nome());
        }
    }

    /** Ha algum jeito de enviar configurado? Sem ele, nenhum e-mail sai. */
    public boolean disponivel() {
        return transporte != null;
    }

    /** Nome do provedor em uso, ou vazio se nenhum (para logs e testes). */
    public String provedor() {
        return transporte == null ? "" : transporte.nome();
    }

    /** @return true se o provedor aceitou o envio; false se nao ha provedor ou o envio falhou. */
    public boolean enviar(String destinatario, String assunto, String corpoHtml) {
        if (transporte == null) {
            log.warn("Envio de e-mail nao configurado; e-mail '{}' para {} NAO foi enviado.", assunto, destinatario);
            return false;
        }
        return transporte.enviar(destinatario, assunto, corpoHtml);
    }

    static Optional<Transporte> escolher(PropriedadesEmail props) {
        String remetente = vazio(props.remetente()) ? REMETENTE_PADRAO : props.remetente().trim();
        String provedor = vazio(props.provedor()) ? "auto" : props.provedor().trim().toLowerCase(Locale.ROOT);

        boolean temBrevo = !vazio(props.brevoApiKey());
        String emailRemetente = emailDoRemetente(remetente);
        if (temBrevo && (emailRemetente == null || emailRemetente.endsWith("@resend.dev"))) {
            log.error("RM_EMAIL_REMETENTE precisa ser o e-mail confirmado como remetente no Brevo "
                    + "(ex.: RuralManager <voce@gmail.com>). O Brevo nao sera usado.");
            temBrevo = false;
        }
        Optional<Transporte> brevo = temBrevo
                ? Optional.of(new TransporteBrevo(props.brevoApiKey().trim(), nomeDoRemetente(remetente), emailRemetente))
                : Optional.empty();
        Optional<Transporte> resend = vazio(props.resendApiKey())
                ? Optional.empty()
                : Optional.of(new TransporteResend(props.resendApiKey().trim(), remetente));

        return switch (provedor) {
            case "brevo" -> avisarSeVazio(brevo, "RM_EMAIL_PROVEDOR=brevo, mas o Brevo nao esta configurado.");
            case "resend" -> avisarSeVazio(resend, "RM_EMAIL_PROVEDOR=resend, mas RM_RESEND_API_KEY esta vazia.");
            case "auto" -> brevo.isPresent() ? brevo : resend;
            default -> {
                log.error("RM_EMAIL_PROVEDOR='{}' desconhecido (use brevo, resend ou deixe vazio).", provedor);
                yield Optional.empty();
            }
        };
    }

    /** "RuralManager <x@y.com>" vira "x@y.com"; "x@y.com" fica igual; sem @, null. */
    static String emailDoRemetente(String remetente) {
        int i = remetente.indexOf('<');
        int j = remetente.indexOf('>', i + 1);
        String email = (i >= 0 && j > i ? remetente.substring(i + 1, j) : remetente).trim().toLowerCase(Locale.ROOT);
        return email.matches("[^\\s@<>,;]+@[^\\s@<>,;]+\\.[^\\s@<>,;]+") ? email : null;
    }

    /** "RuralManager <x@y>" vira "RuralManager"; sem nome, "RuralManager". */
    static String nomeDoRemetente(String remetente) {
        int i = remetente.indexOf('<');
        String nome = (i >= 0 ? remetente.substring(0, i) : "").trim().replace("\"", "");
        return nome.isEmpty() ? "RuralManager" : nome;
    }

    private static Optional<Transporte> avisarSeVazio(Optional<Transporte> t, String aviso) {
        if (t.isEmpty()) {
            log.error(aviso);
        }
        return t;
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
