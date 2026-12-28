package br.com.ruralmanager.usuario;

/**
 * Perfil de acesso do usuario.
 *
 * ADMIN atende a operacao do sistema e nao possui produtor vinculado. SUPORTE so atende os chamados
 * (ve, resolve e reabre), sem produtor e sem acesso a usuarios ou catalogos. PRODUTOR e OPERADOR
 * pertencem sempre a um produtor e enxergam apenas os dados dele.
 */
public enum PerfilUsuario {

    /** Operacao do sistema. Sem produtor vinculado. Tambem atende os chamados. */
    ADMIN,

    /** O proprio produtor rural. Acesso total aos dados da propriedade. */
    PRODUTOR,

    /** Quem lanca dados em nome do produtor: conjuge, filho, contador. */
    OPERADOR,

    /** Equipe de suporte: so os chamados. Sem produtor vinculado. */
    SUPORTE;

    /** Indica se o perfil exige vinculo com um produtor. */
    public boolean exigeProdutor() {
        return this == PRODUTOR || this == OPERADOR;
    }

    /** Quem atende os chamados de todos os usuarios. */
    public boolean atendeChamados() {
        return this == ADMIN || this == SUPORTE;
    }
}
