-- Fecha de vez a API REST publica do Supabase.
--
-- O RuralManager conecta direto ao Postgres pelo JDBC e nao usa a API REST que o Supabase publica
-- para o schema public. A V8 ligou o RLS sem politicas, o que ja impede os papeis anon e
-- authenticated de ler ou escrever as tabelas. So a tabela de historico do Flyway tinha ficado sem
-- RLS. Em vez de mexer nela aqui (o Flyway a mantem travada durante a migration), esta migration
-- tira desses papeis qualquer privilegio nas tabelas e sequencias, agora e nas que vierem: sem
-- privilegio, a API REST nao le nem escreve nada, com ou sem RLS.
-- Os papeis so existem no Supabase; em outro Postgres (testes, maquina local) nada muda.

DO $$
DECLARE
    papel TEXT;
BEGIN
    FOREACH papel IN ARRAY ARRAY['anon', 'authenticated'] LOOP
        IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = papel) THEN
            EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA public FROM %I', papel);
            EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM %I', papel);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE ALL ON TABLES FROM %I', papel);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE ALL ON SEQUENCES FROM %I', papel);
        END IF;
    END LOOP;
END
$$;
