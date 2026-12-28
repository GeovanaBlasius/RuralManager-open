-- Corrige a acentuacao dos nomes que a V7 carregou sem acento.
-- So troca o nome quando a forma com acento ainda nao existe (os nomes sao unicos),
-- e os ids continuam os mesmos, entao nenhum lancamento perde o vinculo.

CREATE TEMPORARY TABLE acento_catalogo (tabela TEXT, de TEXT, para TEXT) ON COMMIT DROP;
INSERT INTO acento_catalogo VALUES
    ('produto',         'Feijao',                'Feijão'),
    ('unidade_medida',  'Duzia',                 'Dúzia'),
    ('categoria_gasto', 'Mao de obra',           'Mão de obra'),
    ('categoria_gasto', 'Maquinario',            'Maquinário'),
    ('categoria_gasto', 'Combustivel',           'Combustível'),
    ('categoria_gasto', 'Energia eletrica',      'Energia elétrica'),
    ('destino',         'Consumo proprio',       'Consumo próprio'),
    ('destino',         'Alimentacao animal',    'Alimentação animal'),
    ('destino',         'Parceria ou meacao',    'Parceria ou meação'),
    ('destino',         'Perda apos a colheita', 'Perda após a colheita'),
    ('destino',         'Doacao',                'Doação');

DO $$
DECLARE r RECORD;
BEGIN
    FOR r IN SELECT * FROM acento_catalogo LOOP
        EXECUTE format(
            'UPDATE %I SET nome = $1, updated_at = NOW() WHERE nome = $2 '
            'AND NOT EXISTS (SELECT 1 FROM %I WHERE nome = $1)', r.tabela, r.tabela)
        USING r.para, r.de;
    END LOOP;
END $$;
