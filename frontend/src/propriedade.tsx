import { useQuery, useQueryClient } from '@tanstack/react-query';
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api, ApiError } from './api/client';
import type { Propriedade } from './api/types';
import { useAuth } from './auth';
import { cofreDoAparelho } from './lib/cofre';
import { guardarPropriedades, lerPropriedades } from './lib/listasOffline';
import {
  EVENTO_PROPRIEDADE_SEM_ACESSO, gravarPropriedadeEscolhida, lerPropriedadeEscolhida, resolverPropriedade,
  type PropriedadeResumo,
} from './lib/propriedadeEscolhida';

interface ContextoPropriedade {
  /** Propriedades que a pessoa pode usar. Vazia para admin e suporte, ou enquanto carrega. */
  propriedades: PropriedadeResumo[];
  /** Detalhes completos (so com internet). */
  detalhes: Propriedade[];
  /** A propriedade em uso: tudo o que aparece e tudo o que se lanca e dela. */
  atual: PropriedadeResumo | null;
  carregando: boolean;
  /** Troca a propriedade em uso: tudo o que estava na tela e descartado e buscado de novo para a outra. */
  trocar: (id: number) => Promise<void>;
}

const Ctx = createContext<ContextoPropriedade | null>(null);

function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

export function ProvedorPropriedade({ children }: { children: ReactNode }) {
  const { sessao } = useAuth();
  const qc = useQueryClient();
  const usuarioId = sessao?.usuario.id;
  const usaPropriedade = sessao?.usuario.perfil === 'PRODUTOR' || sessao?.usuario.perfil === 'OPERADOR';
  const [escolhida, setEscolhida] = useState<number | null>(() => (usuarioId ? lerPropriedadeEscolhida(usuarioId) : null));

  useEffect(() => { setEscolhida(usuarioId ? lerPropriedadeEscolhida(usuarioId) : null); }, [usuarioId]);

  const consulta = useQuery({
    queryKey: ['propriedades', usuarioId],
    enabled: usaPropriedade && usuarioId !== undefined,
    staleTime: 60_000,
    queryFn: async (): Promise<{ resumo: PropriedadeResumo[]; detalhes: Propriedade[] }> => {
      const s = armazenamento();
      try {
        const detalhes = await api.get<Propriedade[]>('/api/propriedades');
        const resumo = detalhes.map(({ id, nome, padrao }) => ({ id, nome, padrao }));
        if (s && usuarioId !== undefined) void guardarPropriedades(s, cofreDoAparelho, usuarioId, resumo).catch(() => undefined);
        return { resumo, detalhes };
      } catch (e) {
        // Sem internet: o seletor abre com os nomes guardados (cifrados) da ultima vez.
        if (e instanceof ApiError && e.status === 0 && s && usuarioId !== undefined) {
          const guardada = await lerPropriedades(s, cofreDoAparelho, usuarioId).catch(() => null);
          if (guardada) return { resumo: guardada, detalhes: [] };
        }
        throw e;
      }
    },
  });

  const propriedades = useMemo(() => consulta.data?.resumo ?? [], [consulta.data]);
  const atual = useMemo(() => resolverPropriedade(propriedades, escolhida), [propriedades, escolhida]);

  const recarregarTudo = useCallback(async () => {
    // Para o que ainda estava chegando da outra propriedade, joga fora o que estava na tela e busca de novo.
    const daTela = { predicate: (q: { queryKey: readonly unknown[] }) => q.queryKey[0] !== 'propriedades' };
    await qc.cancelQueries(daTela);
    await qc.resetQueries(daTela);
  }, [qc]);

  // A escolha que vale fica gravada: e ela que vai no cabecalho de cada chamada.
  useEffect(() => {
    if (usuarioId === undefined || !atual || atual.id === escolhida) return;
    gravarPropriedadeEscolhida(usuarioId, atual.id);
    setEscolhida(atual.id);
    // A escolhida deste aparelho nao vale mais: o que veio para ela sai da tela.
    if (escolhida !== null) void recarregarTudo();
  }, [usuarioId, atual, escolhida, recarregarTudo]);

  const trocar = useCallback(async (id: number) => {
    if (usuarioId === undefined || id === atual?.id) return;
    gravarPropriedadeEscolhida(usuarioId, id);
    setEscolhida(id);
    await recarregarTudo();
  }, [usuarioId, atual, recarregarTudo]);

  // O servidor disse que a escolhida nao vale mais (excluida ou acesso tirado): volta para a padrao.
  useEffect(() => {
    const aoPerderAcesso = () => {
      setEscolhida(null);
      void qc.invalidateQueries({ queryKey: ['propriedades'] });
      void recarregarTudo();
    };
    window.addEventListener(EVENTO_PROPRIEDADE_SEM_ACESSO, aoPerderAcesso);
    return () => window.removeEventListener(EVENTO_PROPRIEDADE_SEM_ACESSO, aoPerderAcesso);
  }, [qc, recarregarTudo]);

  const valor = useMemo<ContextoPropriedade>(() => ({
    propriedades, detalhes: consulta.data?.detalhes ?? [], atual, carregando: consulta.isLoading, trocar,
  }), [propriedades, consulta.data, atual, consulta.isLoading, trocar]);

  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>;
}

export function usePropriedade(): ContextoPropriedade {
  const c = useContext(Ctx);
  if (!c) throw new Error('usePropriedade fora do ProvedorPropriedade');
  return c;
}
