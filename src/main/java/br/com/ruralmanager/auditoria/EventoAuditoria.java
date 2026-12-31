package br.com.ruralmanager.auditoria;

/** Tipos de evento do historico de atividades, com o texto que a pessoa le em "Atividade da conta". */
public enum EventoAuditoria {

    LOGIN("Entrou na conta"),
    LOGIN_FALHOU("Tentativa de entrar com senha errada"),
    LOGIN_BLOQUEADO("Entrada bloqueada por muitas tentativas"),
    CADASTRO("Conta criada"),
    EMAIL_CONFIRMADO("E-mail confirmado"),
    RECUPERACAO_PEDIDA("Pediu o código para redefinir a senha"),
    SENHA_REDEFINIDA("Redefiniu a senha pelo código do e-mail"),
    SENHA_ALTERADA("Trocou a senha"),
    SENHA_ALTERACAO_RECUSADA("Tentativa de trocar a senha com a senha atual errada"),
    SAIU_DE_TODOS("Saiu de todos os aparelhos"),
    DADOS_CORRIGIDOS("Corrigiu nome, telefone ou endereço"),
    CPF_CORRIGIDO("Corrigiu o CPF"),
    EMAIL_TROCA_PEDIDA("Pediu para trocar o e-mail"),
    EMAIL_TROCADO("Trocou o e-mail"),
    OPERADOR_CRIADO("Adicionou uma pessoa à equipe"),
    OPERADOR_DESATIVADO("Desligou o acesso de alguém da equipe"),
    OPERADOR_REATIVADO("Religou o acesso de alguém da equipe"),
    SAFRA_EXCLUIDA("Excluiu uma safra, com tudo o que era dela"),
    CULTURA_EXCLUIDA("Excluiu uma cultura, com o que era dela"),
    COLHEITA_EXCLUIDA("Excluiu uma colheita, com o que era dela"),
    GASTO_EXCLUIDO("Excluiu um gasto"),
    SAIDA_EXCLUIDA("Excluiu uma saída"),
    CLIENTE_EXCLUIDO("Excluiu um cliente"),
    VENDA_EXCLUIDA("Excluiu uma venda"),
    DADOS_EXPORTADOS("Baixou uma cópia dos dados"),
    PROPRIEDADE_CRIADA("Cadastrou uma propriedade"),
    PROPRIEDADE_EXCLUIDA("Excluiu uma propriedade, com tudo o que era dela"),
    ACESSO_CONCEDIDO("Deu a alguém da equipe acesso a uma propriedade"),
    ACESSO_ALTERADO("Mudou o que alguém da equipe pode fazer numa propriedade"),
    ACESSO_REVOGADO("Tirou o acesso de alguém da equipe a uma propriedade"),
    DESCONHECIDO("Atividade");

    private final String descricao;

    EventoAuditoria(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }

    /** Um tipo gravado por uma versao mais nova nao derruba a tela de uma versao antiga. */
    static EventoAuditoria deNome(String nome) {
        try {
            return valueOf(nome);
        } catch (IllegalArgumentException e) {
            return DESCONHECIDO;
        }
    }
}
