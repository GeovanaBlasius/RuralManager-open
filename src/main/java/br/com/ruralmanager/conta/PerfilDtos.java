package br.com.ruralmanager.conta;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Correcao de dados pessoais (LGPD, art. 18, III). */
public final class PerfilDtos {

    private PerfilDtos() {
    }

    /** O que a pessoa ve e pode corrigir. Os campos do produtor so vem para o titular. */
    public record PerfilResponse(String nome, String email, String perfil, String cpf, String telefone,
                                 String endereco, String emailPendente) {
    }

    public record DadosRequest(
            @NotBlank(message = "Informe o nome") @Size(max = 120, message = "No máximo 120 caracteres") String nome,
            @Size(max = 20, message = "No máximo 20 caracteres") String telefone,
            @Size(max = 200, message = "No máximo 200 caracteres") String endereco) {
    }

    public record CpfRequest(
            @NotBlank(message = "Informe o CPF") @Size(max = 14) String cpf,
            @NotBlank(message = "Informe a senha atual") @Size(max = 72) String senha) {
    }

    public record EmailRequest(
            @NotBlank(message = "Informe o novo e-mail") @Email(message = "E-mail inválido") @Size(max = 160) String email,
            @NotBlank(message = "Informe a senha atual") @Size(max = 72) String senha) {
    }

    /** pendente = falta confirmar o codigo mandado para o e-mail novo; enviado = o e-mail saiu. */
    public record EmailResponse(boolean pendente, boolean enviado, PerfilResponse perfil) {
    }

    public record ConfirmarEmailRequest(
            @NotBlank(message = "Informe o código")
            @Size(min = 6, max = 6, message = "O código tem 6 dígitos") String codigo) {
    }
}
