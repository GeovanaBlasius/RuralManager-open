-- Historico de atividades da conta e troca de e-mail com confirmacao.
--
-- 1) registro_auditoria: o que aconteceu de importante na conta (entradas, tentativas erradas, senha,
--    equipe, exclusoes, copia e correcao de dados). Guarda so o tipo, a data, se deu certo, os ids de
--    quem fez e sobre qual registro (ex.: "safra:12"); nunca senha, token, codigo, e-mail ou IP.
--    Nao aceita alteracao, e um registro so pode ser apagado depois de 365 dias (prazo de retencao).
--    propriedade_id fica vazio por enquanto: e para quando a conta tiver varias propriedades.
-- 2) troca_de_email: o e-mail novo espera aqui, com o codigo (so o hash) mandado para ele, ate ser
--    confirmado. O e-mail da conta so muda depois da confirmacao.
--
-- So cria tabelas novas: nao muda nem apaga nenhum dado que ja existe.

CREATE TABLE registro_auditoria (
    id             BIGSERIAL PRIMARY KEY,
    criado_em      TIMESTAMPTZ NOT NULL DEFAULT now(),
    tipo           VARCHAR(40) NOT NULL,
    sucesso        BOOLEAN NOT NULL DEFAULT TRUE,
    -- Sem chave estrangeira de proposito: o historico fica mesmo depois que a pessoa sai da equipe.
    usuario_id     BIGINT,
    produtor_id    BIGINT,
    propriedade_id BIGINT,
    alvo           VARCHAR(80)
);

CREATE INDEX idx_auditoria_produtor ON registro_auditoria (produtor_id, criado_em DESC);
CREATE INDEX idx_auditoria_usuario ON registro_auditoria (usuario_id, criado_em DESC);
CREATE INDEX idx_auditoria_data ON registro_auditoria (criado_em);

CREATE FUNCTION registro_auditoria_protegido() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        RAISE EXCEPTION 'O registro de auditoria nao pode ser alterado.';
    END IF;
    IF TG_OP = 'TRUNCATE' THEN
        RAISE EXCEPTION 'O registro de auditoria nao pode ser esvaziado.';
    END IF;
    IF OLD.criado_em > now() - INTERVAL '365 days' THEN
        RAISE EXCEPTION 'Um registro de auditoria so pode ser apagado depois de 365 dias.';
    END IF;
    RETURN OLD;
END
$$;

CREATE TRIGGER registro_auditoria_sem_alteracao
    BEFORE UPDATE OR DELETE ON registro_auditoria
    FOR EACH ROW EXECUTE FUNCTION registro_auditoria_protegido();

CREATE TRIGGER registro_auditoria_sem_truncate
    BEFORE TRUNCATE ON registro_auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION registro_auditoria_protegido();

CREATE TABLE troca_de_email (
    usuario_id  BIGINT PRIMARY KEY REFERENCES usuario (id) ON DELETE CASCADE,
    email_novo  VARCHAR(160) NOT NULL,
    codigo_hash VARCHAR(100) NOT NULL,
    expira_em   TIMESTAMP NOT NULL
);

-- Mesma protecao das outras tabelas (V8 e V13): RLS ligado sem politica e nada para a API publica.
ALTER TABLE registro_auditoria ENABLE ROW LEVEL SECURITY;
ALTER TABLE troca_de_email ENABLE ROW LEVEL SECURITY;

DO $$
DECLARE
    papel TEXT;
BEGIN
    FOREACH papel IN ARRAY ARRAY['anon', 'authenticated'] LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = papel) THEN
            EXECUTE format('REVOKE ALL ON registro_auditoria FROM %I', papel);
            EXECUTE format('REVOKE ALL ON SEQUENCE registro_auditoria_id_seq FROM %I', papel);
            EXECUTE format('REVOKE ALL ON troca_de_email FROM %I', papel);
        END IF;
    END LOOP;
END
$$;
