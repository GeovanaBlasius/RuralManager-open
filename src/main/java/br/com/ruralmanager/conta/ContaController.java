package br.com.ruralmanager.conta;

import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Direitos do titular: baixar os dados e excluir a conta. Exige login (fica sob /api). */
@RestController
@RequestMapping("/api/conta")
public class ContaController {

    private final ContaServico servico;

    public ContaController(ContaServico servico) {
        this.servico = servico;
    }

    @GetMapping("/dados")
    public ResponseEntity<Map<String, Object>> dados() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ruralmanager-meus-dados.json\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(servico.exportar());
    }

    public record ExcluirContaRequest(String senha) {}

    @PostMapping("/excluir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@RequestBody ExcluirContaRequest req) {
        servico.excluir(req.senha());
    }
}
