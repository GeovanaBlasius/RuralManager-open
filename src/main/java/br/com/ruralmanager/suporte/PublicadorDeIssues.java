package br.com.ruralmanager.suporte;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

/**
 * Transforma chamados em issues do repositorio publico, sem dados pessoais. Chamados sensiveis
 * nunca passam por aqui. Se o GitHub falhar, o chamado continua pendente e a tarefa de 15 em 15
 * minutos tenta de novo.
 */
@Service
@EnableConfigurationProperties(PropriedadesGithub.class)
public class PublicadorDeIssues {

    private static final Logger log = LoggerFactory.getLogger(PublicadorDeIssues.class);

    private final ChamadoSuporteRepository chamados;
    private final JdbcTemplate jdbc;
    private final RestClient github;
    private final String repositorio;
    private final boolean disponivel;

    public PublicadorDeIssues(ChamadoSuporteRepository chamados, JdbcTemplate jdbc, PropriedadesGithub props) {
        this.chamados = chamados;
        this.jdbc = jdbc;
        this.repositorio = props.repositorio() == null ? "" : props.repositorio().trim();
        boolean temToken = props.token() != null && !props.token().isBlank();
        boolean repoValido = repositorio.matches("[A-Za-z0-9-]+/[A-Za-z0-9._-]+");
        this.disponivel = temToken && repoValido;
        String base = props.apiUrl() == null || props.apiUrl().isBlank() ? "https://api.github.com" : props.apiUrl();
        this.github = RestClient.builder()
                .baseUrl(base)
                .defaultHeader("Authorization", "Bearer " + (temToken ? props.token().trim() : ""))
                .defaultHeader("Accept", "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .build();
        if (temToken && !repoValido) {
            log.error("RM_GITHUB_REPOSITORIO invalido (use dono/nome). Chamados nao viram issue.");
        }
    }

    /** Ha token e repositorio configurados? */
    public boolean disponivel() {
        return disponivel;
    }

    /**
     * Cria a issue de um chamado pendente. Antes, "reserva" o chamado (pendente vira falso numa
     * unica UPDATE), para a tarefa agendada e o envio logo apos o cadastro nunca criarem duas issues.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void publicar(Long chamadoId) {
        if (!disponivel) {
            return;
        }
        int reservado = jdbc.update("UPDATE chamado_suporte SET github_pendente = FALSE "
                + "WHERE id = ? AND github_pendente = TRUE AND sensivel = FALSE AND github_issue_numero IS NULL", chamadoId);
        if (reservado == 0) {
            return;
        }
        ChamadoSuporte c = chamados.findById(chamadoId).orElse(null);
        if (c == null) {
            return;
        }
        try {
            List<String> conhecidos = new ArrayList<>();
            conhecidos.add(c.getUsuario().getNome());
            conhecidos.add(c.getUsuario().getEmail());
            if (c.getUsuario().getProdutor() != null) {
                conhecidos.add(c.getUsuario().getProdutor().getNome());
                conhecidos.add(c.getUsuario().getProdutor().getCpf());
                conhecidos.add(c.getUsuario().getProdutor().getTelefone());
                // Clientes e pessoas da equipe tambem sao gente: o nome deles nao vai para o GitHub.
                Long pid = c.getUsuario().getProdutor().getId();
                conhecidos.addAll(jdbc.queryForList("SELECT nome FROM cliente WHERE produtor_id = ?", String.class, pid));
                conhecidos.addAll(jdbc.queryForList("SELECT nome FROM usuario WHERE produtor_id = ?", String.class, pid));
            }
            String titulo = "[Suporte] " + Anonimizador.limpar(c.getTitulo(), conhecidos);
            String corpo = "Chamado #" + c.getId() + " aberto pelo app do RuralManager.\n\n"
                    + "**Descrição** (dados pessoais removidos automaticamente):\n\n"
                    + citar(Anonimizador.limpar(c.getDescricao(), conhecidos)) + "\n\n---\n"
                    + "_Issue criada automaticamente. O contato de quem abriu o chamado fica só no sistema._";
            JsonNode resp = github.post()
                    .uri("/repos/" + repositorio + "/issues")
                    .body(Map.of("title", titulo.length() > 250 ? titulo.substring(0, 250) : titulo,
                            "body", corpo, "labels", List.of("suporte")))
                    .retrieve()
                    .body(JsonNode.class);
            if (resp == null || !resp.hasNonNull("number")) {
                throw new IllegalStateException("resposta sem número da issue");
            }
            c.registrarIssue(resp.get("number").asInt(), resp.path("html_url").asText(null));
            log.info("Chamado {} virou a issue #{}.", c.getId(), c.getGithubIssueNumero());
        } catch (Exception e) {
            // Volta a ficar pendente; a tarefa agendada tenta de novo. Sem corpo da resposta no log.
            c.setGithubPendente(true);
            log.warn("Nao foi possivel criar a issue do chamado {}: {}", c.getId(), e.getMessage());
        }
    }

    /** Tenta de novo os chamados que ficaram pendentes (GitHub fora do ar, token trocado...). */
    @Scheduled(fixedDelayString = "PT15M", initialDelayString = "PT2M")
    public void publicarPendentes() {
        if (!disponivel) {
            return;
        }
        for (Long id : jdbc.queryForList("SELECT id FROM chamado_suporte WHERE github_pendente = TRUE "
                + "AND sensivel = FALSE ORDER BY id LIMIT 20", Long.class)) {
            publicar(id);
        }
    }

    private static String citar(String texto) {
        return texto.isBlank() ? "> (vazio)" : "> " + texto.replace("\r", "").replace("\n", "\n> ");
    }
}
