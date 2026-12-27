package br.com.ruralmanager.email;

/** Um jeito de entregar o e-mail (Brevo, Resend...). */
interface Transporte {

    /** Nome curto para os logs. */
    String nome();

    /** @return true se o provedor aceitou a mensagem. Falhas vao para o log, nunca para o cliente. */
    boolean enviar(String destinatario, String assunto, String corpoHtml);
}
