package br.com.ruralmanager.suporte;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Decide se um chamado parece assunto de seguranca ou de dados pessoais. Esses nunca viram issue
 * publica: ficam so no painel e geram um aviso privado por e-mail. Na duvida, trata como sensivel.
 */
public final class ClassificadorDeChamado {

    private static final List<String> SINAIS = List.of(
            "senha", "invad", "invasao", "hack", "ataque", "vazou", "vazamento", "vazad", "vaza ",
            "seguranca", "acesso indevido", "alguem entrou", "entraram na minha", "roub", "golpe",
            "phishing", "fraude", "token", "vulnerab", "brecha", "exploit", "injec", "sql", "xss",
            "conta comprometida", "dados expostos", "dados de outro", "dados de outra", "lgpd",
            "privacidade", "excluir meus dados", "apagar meus dados", "meus dados", "cpf", "cnpj",
            "codigo de verificacao", "dois fatores", "2fa");

    private ClassificadorDeChamado() {
    }

    public static boolean pareceSensivel(String titulo, String descricao) {
        String t = normalizar((titulo == null ? "" : titulo) + " " + (descricao == null ? "" : descricao));
        return SINAIS.stream().anyMatch(t::contains);
    }

    private static String normalizar(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("\\s+", " ") + " ";
    }
}
