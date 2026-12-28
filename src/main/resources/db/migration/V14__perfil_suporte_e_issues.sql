-- Perfil SUPORTE (so atende chamados, sem produtor) e envio dos chamados para issues do GitHub.

ALTER TABLE usuario DROP CONSTRAINT ck_usuario_perfil;
ALTER TABLE usuario ADD CONSTRAINT ck_usuario_perfil
    CHECK (perfil IN ('ADMIN', 'PRODUTOR', 'OPERADOR', 'SUPORTE'));

ALTER TABLE usuario DROP CONSTRAINT ck_usuario_vinculo;
ALTER TABLE usuario ADD CONSTRAINT ck_usuario_vinculo CHECK (
    (perfil IN ('ADMIN', 'SUPORTE') AND produtor_id IS NULL) OR
    (perfil IN ('PRODUTOR', 'OPERADOR') AND produtor_id IS NOT NULL));

-- sensivel: parece assunto de seguranca ou de dados pessoais; nunca vira issue publica.
-- github_pendente: falta criar a issue (a tentativa se repete ate dar certo).
ALTER TABLE chamado_suporte ADD COLUMN sensivel            BOOLEAN      NOT NULL DEFAULT FALSE;
ALTER TABLE chamado_suporte ADD COLUMN github_pendente     BOOLEAN      NOT NULL DEFAULT FALSE;
ALTER TABLE chamado_suporte ADD COLUMN github_issue_numero INTEGER      NULL;
ALTER TABLE chamado_suporte ADD COLUMN github_issue_url    VARCHAR(200) NULL;

CREATE INDEX ix_chamado_suporte_github_pendente ON chamado_suporte (github_pendente) WHERE github_pendente;
