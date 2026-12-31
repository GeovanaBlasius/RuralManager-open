import { describe, expect, it } from 'vitest';
import { criarCofre, novaChave } from './cofre';
import { apagarListas, guardarLista, guardarPropriedades, lerLista, lerPropriedades } from './listasOffline';

function memoria() {
  const dados = new Map<string, string>();
  return { dados, getItem: (k: string) => dados.get(k) ?? null, setItem: (k: string, v: string) => void dados.set(k, v), removeItem: (k: string) => void dados.delete(k) };
}
const cofre = () => { const k = novaChave(); return criarCofre(() => k, async () => undefined); };

describe('listas para lançar sem internet', () => {
  it('guarda cifrado e devolve só para a mesma conta', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 10, 'safras', [{ valor: '7', rotulo: 'Cebola 26/27' }]);
    expect([...s.dados.values()].join('')).not.toContain('Cebola');
    expect(await lerLista(s, c, 1, 10, 'safras')).toEqual([{ valor: '7', rotulo: 'Cebola 26/27' }]);
    expect(await lerLista(s, c, 2, 10, 'safras')).toBeNull();
  });

  it('não guarda listas com dados de clientes ou de estoque', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 10, 'clientes', [{ valor: '1', rotulo: 'João' }]);
    await guardarLista(s, c, 1, 10, 'colheitas', [{ valor: '1', rotulo: 'restam 300 cx' }]);
    expect(s.dados.size).toBe(0);
  });

  it('a safra de uma propriedade não aparece na outra', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 10, 'safras', [{ valor: '7', rotulo: 'Cebola 26/27' }]);
    await guardarLista(s, c, 1, 20, 'safras', [{ valor: '8', rotulo: 'Milho 2026' }]);
    expect(await lerLista(s, c, 1, 10, 'safras')).toEqual([{ valor: '7', rotulo: 'Cebola 26/27' }]);
    expect(await lerLista(s, c, 1, 20, 'safras')).toEqual([{ valor: '8', rotulo: 'Milho 2026' }]);
  });

  it('guarda os nomes das propriedades cifrados e apaga as listas de quem saiu', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 20, 'safras', [{ valor: '8', rotulo: 'Milho 2026' }]);
    await guardarPropriedades(s, c, 1, [{ id: 10, nome: 'Sítio do Morro', padrao: true }]);
    expect([...s.dados.values()].join('')).not.toContain('Sítio');
    expect(await lerPropriedades(s, c, 1)).toEqual([{ id: 10, nome: 'Sítio do Morro', padrao: true }]);
    expect(await lerLista(s, c, 1, 20, 'safras')).toBeNull();
  });

  it('descarta o formato antigo, sem propriedade', async () => {
    const s = memoria(); const c = cofre();
    s.setItem('rm:listas-cifradas', await c.cifrar(JSON.stringify({ usuarioId: 1, listas: { safras: [{ valor: '1', rotulo: 'x' }] } })));
    expect(await lerLista(s, c, 1, null, 'safras')).toBeNull();
  });

  it('apaga tudo', async () => {
    const s = memoria(); const c = cofre();
    await guardarLista(s, c, 1, 10, 'unidades', [{ valor: '1', rotulo: 'Caixa' }]);
    apagarListas(s);
    expect(s.dados.size).toBe(0);
  });
});
