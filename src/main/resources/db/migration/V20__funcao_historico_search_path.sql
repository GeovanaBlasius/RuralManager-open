-- Aviso do Supabase (Advisors, "Function Search Path Mutable"): a funcao que protege o historico de
-- atividades (V19) rodava com o search_path de quem a chamasse. Fixar um search_path vazio impede que
-- alguem com permissao de criar objetos troque, por exemplo, a funcao now() que ela usa.
-- So muda uma configuracao da funcao: nao mexe em nenhum dado.
ALTER FUNCTION registro_auditoria_protegido() SET search_path = '';
