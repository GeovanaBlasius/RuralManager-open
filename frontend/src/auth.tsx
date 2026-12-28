import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api, EVENTO_SESSAO_EXPIRADA } from './api/client';
import { useQueryClient } from '@tanstack/react-query';
import { gravarSessao, lerSessao, limparSessao, sessaoVencida, type Sessao, type Usuario } from './api/sessao';
import { apagarDadosDoAparelho } from './lib/dadosLocais';
import type { AuthResponse, CadastroResponse } from './api/types';

export interface DadosCadastro {
  nome: string;
  cpf: string;
  telefone: string;
  email: string;
  senha: string;
}

interface ContextoAuth {
  sessao: Sessao | null;
  entrar: (email: string, senha: string) => Promise<void>;
  /** Com verificação de e-mail ligada, a sessão só nasce depois de confirmar o código (ver confirmarEmail). */
  cadastrar: (dados: DadosCadastro) => Promise<CadastroResponse>;
  confirmarEmail: (email: string, codigo: string) => Promise<void>;
  /** Sai da conta e apaga deste aparelho tudo o que e dela (fila, listas, PIN, ultimas escolhas). */
  sair: () => Promise<void>;
  /** Troca a propria senha: os outros aparelhos saem da conta; este recebe um token novo e continua. */
  trocarSenha: (senhaAtual: string, novaSenha: string) => Promise<void>;
  /**
   * Encerra a sessao em todos os aparelhos, inclusive neste. Como na sessao vencida, os lancamentos feitos
   * sem internet continuam guardados (cifrados) para enviar depois de entrar de novo.
   */
  sairDeTodos: () => Promise<void>;
  /** Depois de corrigir nome ou e-mail: atualiza o que o app mostra, sem novo login. */
  atualizarUsuario: (mudancas: Partial<Pick<Usuario, 'nome' | 'email' | 'produtorNome'>>) => void;
}

const Ctx = createContext<ContextoAuth | null>(null);

function deResposta(r: AuthResponse): Sessao {
  return { token: r.token, expiraEm: Date.now() + r.expiraEmSegundos * 1000, usuario: r.usuario };
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(() => lerSessao());

  const aplicar = useCallback((r: AuthResponse) => {
    const s = deResposta(r);
    gravarSessao(s);
    setSessao(s);
  }, []);

  const qc = useQueryClient();

  const sair = useCallback(async () => {
    await apagarDadosDoAparelho();
    qc.clear();
    setSessao(null);
  }, [qc]);

  // Sessao vencida (o servidor recusou o token): pede login de novo, mas guarda a fila cifrada para enviar
  // depois do login. Os dados que estavam na memoria do app saem.
  const expirou = useCallback(() => {
    limparSessao();
    qc.clear();
    setSessao(null);
  }, [qc]);

  useEffect(() => {
    window.addEventListener(EVENTO_SESSAO_EXPIRADA, expirou);
    // A sessao vencida so ficou aberta porque estava sem internet: com a rede de volta, pede login.
    const aoVoltarRede = () => { if (sessao && sessaoVencida(sessao)) expirou(); };
    window.addEventListener('online', aoVoltarRede);
    return () => {
      window.removeEventListener(EVENTO_SESSAO_EXPIRADA, expirou);
      window.removeEventListener('online', aoVoltarRede);
    };
  }, [expirou, sessao]);

  const valor = useMemo<ContextoAuth>(
    () => ({
      sessao,
      sair,
      entrar: async (email, senha) => aplicar(await api.post<AuthResponse>('/api/auth/login', { email, senha })),
      cadastrar: async (d) => {
        const r = await api.post<CadastroResponse>('/api/auth/cadastro', {
          nome: d.nome,
          cpf: d.cpf,
          telefone: d.telefone || null,
          email: d.email,
          senha: d.senha,
        });
        if (r.sessao) aplicar(r.sessao);
        return r;
      },
      confirmarEmail: async (email, codigo) =>
        aplicar(await api.post<AuthResponse>('/api/auth/verificar-email', { email, codigo })),
      trocarSenha: async (senhaAtual, novaSenha) =>
        aplicar(await api.post<AuthResponse>('/api/auth/senha', { senhaAtual, novaSenha })),
      sairDeTodos: async () => {
        await api.post<void>('/api/auth/sair-de-todos', {});
        expirou();
      },
      atualizarUsuario: (mudancas) => {
        setSessao((atual) => {
          if (!atual) return atual;
          const nova = { ...atual, usuario: { ...atual.usuario, ...mudancas } };
          gravarSessao(nova);
          return nova;
        });
      },
    }),
    [sessao, sair, aplicar, expirou],
  );
  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>;
}

export function useAuth(): ContextoAuth {
  const c = useContext(Ctx);
  if (!c) throw new Error('useAuth fora do AuthProvider');
  return c;
}
