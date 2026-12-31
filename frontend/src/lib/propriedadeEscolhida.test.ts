import { describe, expect, it } from 'vitest';
import { gravarPropriedadeEscolhida, lerPropriedadeEscolhida, resolverPropriedade } from './propriedadeEscolhida';

function memoria() {
  const m = new Map<string, string>();
  return { m, getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) };
}

const lista = [
  { id: 10, nome: 'Sítio do Morro', padrao: false },
  { id: 20, nome: 'Chácara', padrao: true },
];

describe('propriedade em uso', () => {
  it('usa a escolhida quando ainda pode, senão a padrão, senão a primeira', () => {
    expect(resolverPropriedade(lista, 10)?.id).toBe(10);
    expect(resolverPropriedade(lista, 99)?.id).toBe(20); // excluída ou acesso tirado
    expect(resolverPropriedade(lista, null)?.id).toBe(20);
    expect(resolverPropriedade([{ id: 5, nome: 'X', padrao: false }], null)?.id).toBe(5);
    expect(resolverPropriedade([], 10)).toBeNull();
  });

  it('guarda só o número, por usuário, e aceita apagar', () => {
    const s = memoria();
    gravarPropriedadeEscolhida(1, 10, s);
    expect(lerPropriedadeEscolhida(1, s)).toBe(10);
    expect(lerPropriedadeEscolhida(2, s)).toBeNull();
    expect([...s.m.values()]).toEqual(['10']);
    gravarPropriedadeEscolhida(1, null, s);
    expect(lerPropriedadeEscolhida(1, s)).toBeNull();
  });

  it('ignora valor estragado e armazenamento bloqueado', () => {
    const s = memoria();
    s.setItem('rm:propriedade:1', 'abc');
    expect(lerPropriedadeEscolhida(1, s)).toBeNull();
    const quebrado = { getItem: () => { throw new Error('x'); }, setItem: () => { throw new Error('x'); }, removeItem: () => undefined };
    expect(lerPropriedadeEscolhida(1, quebrado)).toBeNull();
    expect(() => gravarPropriedadeEscolhida(1, 10, quebrado)).not.toThrow();
  });
});

describe('permissões da propriedade em uso', () => {
  it('o que não veio do servidor conta como liberado (o servidor confere sempre)', async () => {
    const { permissoesDe } = await import('./propriedadeEscolhida');
    expect(permissoesDe(null)).toEqual({ lancar: true, editar: true, verValores: true });
    expect(permissoesDe({ id: 1, nome: 'A', padrao: true })).toEqual({ lancar: true, editar: true, verValores: true });
    expect(permissoesDe({ id: 1, nome: 'A', padrao: true, podeLancar: true, podeEditar: false, podeVerValores: false }))
      .toEqual({ lancar: true, editar: false, verValores: false });
  });
});
