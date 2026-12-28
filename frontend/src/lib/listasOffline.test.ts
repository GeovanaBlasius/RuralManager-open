import { describe, expect, it } from 'vitest';
import { criarCofre, novaChave } from './cofre';
import { apagarListas, guardarLista, lerLista } from './listasOffline';

function memoria() {
  const dados = new Map<string, string>();
  return { dados, getItem: (k: string) => dados.get(k) ?? null, setItem: (k: string, v: string) => void dados.set(k, v), removeItem: (k: string) => void dados.delete(k) };
}
const cofre = () => { const k = novaChave(); return criarCofre(() => k, async () => undefined); };

describe('listas para lançar sem internet', () => {
  it('guarda cifrado e devolve só para a mesma conta', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 'safras', [{ valor: '7', rotulo: 'Cebola 26/27' }]);
    expect([...s.dados.values()].join('')).not.toContain('Cebola');
    expect(await lerLista(s, c, 1, 'safras')).toEqual([{ valor: '7', rotulo: 'Cebola 26/27' }]);
    expect(await lerLista(s, c, 2, 'safras')).toBeNull();
  });

  it('não guarda listas com dados de clientes ou de estoque', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 'clientes', [{ valor: '1', rotulo: 'João' }]);
    await guardarLista(s, c, 1, 'colheitas', [{ valor: '1', rotulo: 'restam 300 cx' }]);
    expect(s.dados.size).toBe(0);
  });

  it('apaga tudo', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 'unidades', [{ valor: '1', rotulo: 'Caixa' }]);
    apagarListas(s);
    expect(s.dados.size).toBe(0);
  });
});
