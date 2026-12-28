-- Nome livre da safra, escolhido pelo produtor (ex.: "Cebola 26/27"). Opcional: sem nome, a safra
-- continua aparecendo pelos anos (2026 ou 2026/2027). Os anos e as datas reais de plantio e de
-- colheita nao mudam; o ano oficial de cada colheita e o ano da data em que ela foi colhida.
ALTER TABLE safra ADD COLUMN nome VARCHAR(40) NULL;
