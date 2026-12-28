package br.com.ruralmanager.email;

import br.com.ruralmanager.comum.Mascara;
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
 * Provedores: API do Gmail (RM_GMAIL_CLIENT_ID, RM_GMAIL_CLIENT_SECRET, RM_GMAIL_REFRESH_TOKEN) ou Resend
 * (RM_RESEND_API_KEY). Com RM_EMAIL_PROVEDOR vazio, o Gmail tem preferencia quando esta configurado.
 * SMTP nao e usado: o plano gratuito do Render bloqueia as portas de SMTP. Passo a passo em docs/EMAIL.md.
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
            log.warn("Nenhum envio de e-mail configurado (Gmail ou Resend): cadastro com verificacao e "
                    + "recuperação de senha ficam indisponíveis. Veja docs/EMAIL.md.");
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
            log.warn("Envio de e-mail nao configurado; e-mail '{}' para {} NAO foi enviado.", assunto, Mascara.email(destinatario));
            return false;
        }
        return transporte.enviar(destinatario, assunto, corpoHtml);
    }

    static Optional<Transporte> escolher(PropriedadesEmail props) {
        String remetente = vazio(props.remetente()) ? REMETENTE_PADRAO : props.remetente().trim();
        String provedor = vazio(props.provedor()) ? "auto" : props.provedor().trim().toLowerCase(Locale.ROOT);

        boolean temGmail = !vazio(props.gmailClientId()) && !vazio(props.gmailClientSecret())
                && !vazio(props.gmailRefreshToken());
        String emailRemetente = emailDoRemetente(remetente);
        if (temGmail && (emailRemetente == null || emailRemetente.endsWith("@resend.dev"))) {
            log.error("RM_EMAIL_REMETENTE precisa ser o e-mail da conta Gmail que autorizou o envio "
                    + "(ex.: RuralManager <conta@gmail.com>). O Gmail não será usado.");
            temGmail = false;
        }
        Optional<Transporte> gmail = temGmail
                ? Optional.of(new TransporteGmailApi(props.gmailClientId().trim(), props.gmailClientSecret().trim(),
                        props.gmailRefreshToken().trim(), nomeDoRemetente(remetente), emailRemetente))
                : Optional.empty();
        Optional<Transporte> resend = vazio(props.resendApiKey())
                ? Optional.empty()
                : Optional.of(new TransporteResend(props.resendApiKey().trim(), remetente));

        return switch (provedor) {
            case "gmail" -> avisarSeVazio(gmail, "RM_EMAIL_PROVEDOR=gmail, mas o Gmail não está configurado.");
            case "resend" -> avisarSeVazio(resend, "RM_EMAIL_PROVEDOR=resend, mas RM_RESEND_API_KEY esta vazia.");
            case "auto" -> gmail.isPresent() ? gmail : resend;
            default -> {
                log.error("RM_EMAIL_PROVEDOR='{}' desconhecido (use gmail, resend ou deixe vazio).", provedor);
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
