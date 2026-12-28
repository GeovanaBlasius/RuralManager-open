-- Chave que o aparelho gera para cada lancamento feito sem internet. Se o mesmo lancamento chegar
-- duas vezes (a conexao caiu depois de salvar, antes da resposta voltar), o segundo envio devolve o
-- registro ja salvo em vez de criar outro. Nula para o que foi lancado com internet.
ALTER TABLE gasto ADD COLUMN chave_envio uuid;
ALTER TABLE colheita ADD COLUMN chave_envio uuid;
ALTER TABLE saida ADD COLUMN chave_envio uuid;
CREATE UNIQUE INDEX uk_gasto_chave_envio ON gasto (chave_envio) WHERE chave_envio IS NOT NULL;
CREATE UNIQUE INDEX uk_colheita_chave_envio ON colheita (chave_envio) WHERE chave_envio IS NOT NULL;
CREATE UNIQUE INDEX uk_saida_chave_envio ON saida (chave_envio) WHERE chave_envio IS NOT NULL;
