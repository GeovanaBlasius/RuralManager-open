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
 * Provedores: Gmail via Apps Script (RM_GMAIL_SCRIPT_URL + RM_GMAIL_SCRIPT_SEGREDO) ou Resend
 * (RM_RESEND_API_KEY). Com RM_EMAIL_PROVEDOR vazio, o Gmail tem preferencia quando esta configurado.
 * Passo a passo em docs/EMAIL.md.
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

        boolean temGmail = !vazio(props.gmailScriptUrl()) && !vazio(props.gmailScriptSegredo());
        boolean temResend = !vazio(props.resendApiKey());
        if (temGmail && !TransporteGmailScript.urlValida(props.gmailScriptUrl())) {
            log.error("RM_GMAIL_SCRIPT_URL invalida: precisa ser a URL do app da Web do Apps Script "
                    + "(https://script.google.com/macros/s/.../exec). O Gmail nao sera usado.");
            temGmail = false;
        }
        if (temGmail && props.gmailScriptSegredo().trim().length() < 24) {
            log.error("RM_GMAIL_SCRIPT_SEGREDO curto demais (minimo 24 caracteres). O Gmail nao sera usado.");
            temGmail = false;
        }

        Optional<Transporte> gmail = temGmail
                ? Optional.of(new TransporteGmailScript(props.gmailScriptUrl(), props.gmailScriptSegredo().trim(),
                        nomeDoRemetente(remetente)))
                : Optional.empty();
        Optional<Transporte> resend = temResend
                ? Optional.of(new TransporteResend(props.resendApiKey().trim(), remetente))
                : Optional.empty();

        return switch (provedor) {
            case "gmail" -> avisarSeVazio(gmail, "RM_EMAIL_PROVEDOR=gmail, mas o Gmail nao esta configurado.");
            case "resend" -> avisarSeVazio(resend, "RM_EMAIL_PROVEDOR=resend, mas RM_RESEND_API_KEY esta vazia.");
            case "auto" -> gmail.isPresent() ? gmail : resend;
            default -> {
                log.error("RM_EMAIL_PROVEDOR='{}' desconhecido (use gmail, resend ou deixe vazio).", provedor);
                yield Optional.empty();
            }
        };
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
