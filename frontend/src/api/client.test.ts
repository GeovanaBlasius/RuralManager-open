import { describe, expect, it, vi } from 'vitest';
import { deveTentarDeNovo } from './client';

const base = { metodo: 'GET', falhouRede: false, semInternet: false };

describe('deveTentarDeNovo (servidor acordando)', () => {
  it('repete GET quando a conexão falha', () => {
    expect(deveTentarDeNovo({ ...base, falhouRede: true })).toBe(true);
  });

  it('não repete POST que falhou na rede (poderia duplicar o lançamento)', () => {
    expect(deveTentarDeNovo({ ...base, metodo: 'POST', falhouRede: true })).toBe(false);
  });

  it('repete qualquer método quando o proxy responde 502/503/504 em HTML', () => {
    expect(deveTentarDeNovo({ ...base, metodo: 'POST', status: 503, tipoConteudo: 'text/html' })).toBe(true);
    expect(deveTentarDeNovo({ ...base, status: 502, tipoConteudo: null })).toBe(true);
  });

  it('não repete 503 da própria API (JSON)', () => {
    expect(deveTentarDeNovo({ ...base, status: 503, tipoConteudo: 'application/problem+json' })).toBe(false);
  });

  it('não repete sem internet nem em erro comum', () => {
    expect(deveTentarDeNovo({ ...base, falhouRede: true, semInternet: true })).toBe(false);
    expect(deveTentarDeNovo({ ...base, status: 422, tipoConteudo: 'application/problem+json' })).toBe(false);
    expect(deveTentarDeNovo({ ...base, status: 500, tipoConteudo: 'text/html' })).toBe(false);
  });
});

describe('propriedade em cada chamada', () => {
  it('manda a propriedade escolhida e, se o servidor disser que não vale mais, esquece a escolha', async () => {
    const m = new Map<string, string>();
    const mem = { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k), clear: () => m.clear() };
    vi.stubGlobal('localStorage', mem);
    vi.stubGlobal('window', Object.assign(new EventTarget(), { localStorage: mem }));
    const { api, ApiError } = await import('./client');
    const { gravarSessao } = await import('./sessao');
    const { gravarPropriedadeEscolhida, lerPropriedadeEscolhida, EVENTO_PROPRIEDADE_SEM_ACESSO } = await import('../lib/propriedadeEscolhida');
    gravarSessao({ token: 't', expiraEm: Date.now() + 60_000, usuario: { id: 1, nome: 'A', email: 'a@exemplo.com', perfil: 'PRODUTOR', produtorId: 1, produtorNome: 'A' } });
    gravarPropriedadeEscolhida(1, 10);
    const cabecalhos: Record<string, string>[] = [];
    let avisou = false;
    window.addEventListener(EVENTO_PROPRIEDADE_SEM_ACESSO, () => { avisou = true; });
    const original = globalThis.fetch;
    globalThis.fetch = (async (_url: string, init: RequestInit) => {
      cabecalhos.push(init.headers as Record<string, string>);
      return new Response(JSON.stringify({ detail: 'sem acesso', codigo: 'PROPRIEDADE_SEM_ACESSO' }),
        { status: 404, headers: { 'Content-Type': 'application/problem+json' } });
    }) as typeof fetch;
    try {
      // Lancamento guardado de outra propriedade: manda a dele e nao mexe na escolha.
      await expect(api.post('/api/gastos', {}, { 'X-Propriedade-Id': '20' })).rejects.toBeInstanceOf(ApiError);
      expect(cabecalhos[0]['X-Propriedade-Id']).toBe('20');
      expect(lerPropriedadeEscolhida(1)).toBe(10);
      expect(avisou).toBe(false);
      await expect(api.get('/api/safras')).rejects.toBeInstanceOf(ApiError);
      expect(cabecalhos[1]['X-Propriedade-Id']).toBe('10');
      expect(lerPropriedadeEscolhida(1)).toBeNull();
      expect(avisou).toBe(true);
    } finally {
      globalThis.fetch = original;
      vi.unstubAllGlobals();
    }
  });
});
