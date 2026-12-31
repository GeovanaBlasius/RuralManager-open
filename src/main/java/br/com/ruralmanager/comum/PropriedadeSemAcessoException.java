package br.com.ruralmanager.comum;

/**
 * A propriedade pedida no cabecalho nao existe para esta pessoa (de outra conta, excluida ou acesso tirado).
 * Responde 404, como qualquer registro de outra conta, com o codigo PROPRIEDADE_SEM_ACESSO para o app
 * voltar para uma propriedade que a pessoa pode usar.
 */
public class PropriedadeSemAcessoException extends RuntimeException {
    public PropriedadeSemAcessoException() {
        super("Você não tem acesso a esta propriedade, ou ela foi excluída.");
    }
}
