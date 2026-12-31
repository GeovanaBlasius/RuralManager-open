package br.com.ruralmanager.propriedade;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class PropriedadeDtos {

    private PropriedadeDtos() {
    }

    /** Uma propriedade que a pessoa pode usar, com o papel dela ali e o que ela pode fazer (o titular, tudo). */
    public record PropriedadeResponse(Long id, String nome, String municipio, String uf, String localidade,
                                      BigDecimal areaHa, String observacoes, String papel, boolean padrao,
                                      boolean podeLancar, boolean podeEditar, boolean podeVerValores) {
    }

    /** O acesso de uma pessoa da equipe a uma propriedade do titular, para a tela Equipe. */
    public record AcessoDaEquipe(Long propriedadeId, String nome, boolean ativo, boolean podeLancar, boolean podeEditar,
                                 boolean podeVerValores) {
    }

    public record AlterarAcesso(@jakarta.validation.constraints.NotNull(message = "Diga se a pessoa tem acesso") Boolean ativo,
                                boolean podeLancar, boolean podeEditar, boolean podeVerValores) {
    }

    public record PropriedadeRequest(
            @NotBlank(message = "Informe o nome da propriedade") @Size(max = 80, message = "No máximo 80 caracteres") String nome,
            @Size(max = 80, message = "No máximo 80 caracteres") String municipio,
            @Pattern(regexp = "^$|^[A-Za-z]{2}$", message = "Use a sigla do estado, como SC") String uf,
            @Size(max = 120, message = "No máximo 120 caracteres") String localidade,
            @DecimalMin(value = "0.01", message = "A área precisa ser maior que zero")
            @Digits(integer = 8, fraction = 2, message = "Área inválida") BigDecimal areaHa,
            @Size(max = 255, message = "No máximo 255 caracteres") String observacoes) {
    }

    /** O que vai junto se a propriedade for excluida, para o aviso antes de confirmar. */
    public record PreviaExclusao(String nome, long safras, long culturas, long colheitas, long gastos, long saidas,
                                 long clientes, long vendas, long pessoasComAcesso) {
    }

    public record ExcluirRequest(@NotBlank(message = "Digite a sua senha para confirmar") @Size(max = 72) String senha) {
    }
}
