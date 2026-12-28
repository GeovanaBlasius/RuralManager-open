-- Sessoes que podem ser encerradas de verdade.
--
-- O token (JWT) leva este numero, e ele e conferido a cada requisicao contra o usuario. Quando a pessoa
-- troca ou redefine a senha, pede "sair de todos os aparelhos" ou e desativada pelo titular, o numero sobe
-- e os tokens antigos deixam de valer na hora, em vez de valer ate expirar.
--
-- So acrescenta uma coluna: nao muda nem apaga nenhum dado que ja existe.

ALTER TABLE usuario ADD COLUMN versao_sessao INTEGER NOT NULL DEFAULT 0;
