package br.com.ruralmanager.suporte;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param token       token do GitHub com permissao so de Issues (leitura e escrita) no repositorio
 * @param repositorio "dono/nome", por exemplo GeovanaBlasius/RuralManager-open
 * @param apiUrl      endereco da API do GitHub (trocado so nos testes)
 * @param avisoEmail  e-mail que recebe o aviso privado de chamado de seguranca
 */
@ConfigurationProperties(prefix = "rm.github")
public record PropriedadesGithub(String token, String repositorio, String apiUrl, String avisoEmail) {
}
