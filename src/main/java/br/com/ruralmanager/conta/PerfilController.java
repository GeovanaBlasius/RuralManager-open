package br.com.ruralmanager.conta;

import br.com.ruralmanager.conta.PerfilDtos.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Correcao dos proprios dados pessoais (qualquer perfil; CPF, telefone e endereco so o titular). */
@RestController
@RequestMapping("/api/conta/perfil")
public class PerfilController {

    private final PerfilServico servico;

    public PerfilController(PerfilServico servico) {
        this.servico = servico;
    }

    @GetMapping
    public PerfilResponse ver() {
        return servico.ver();
    }

    @PutMapping
    public PerfilResponse corrigir(@Valid @RequestBody DadosRequest req) {
        return servico.corrigirDados(req);
    }

    @PutMapping("/cpf")
    public PerfilResponse corrigirCpf(@Valid @RequestBody CpfRequest req) {
        return servico.corrigirCpf(req);
    }

    @PutMapping("/email")
    public EmailResponse trocarEmail(@Valid @RequestBody EmailRequest req) {
        return servico.trocarEmail(req);
    }

    @PostMapping("/email/confirmar")
    public PerfilResponse confirmarEmail(@Valid @RequestBody ConfirmarEmailRequest req) {
        return servico.confirmarEmail(req);
    }

    @DeleteMapping("/email")
    public PerfilResponse cancelarTrocaDeEmail() {
        return servico.cancelarTrocaDeEmail();
    }
}
