import { describe, expect, it } from 'vitest';
import type { Painel } from '../api/types';
import { oQueFalta } from './Painel';

const painel = (p: Partial<Painel>): Painel => ({
  totalSafras: 0, custoTotal: 0, receitaTotal: 0, lucroTotal: 0, safras: [], porAnoDaColheita: [], ...p,
});
const safra = (culturas: number) => ({ safraId: 1, rotulo: '2026', culturas, areaHa: 1, custo: 0, receita: 0, lucro: 0 });

describe('botões do Início', () => {
  it('sem safra: colheita e venda pedem a safra', () => {
    const f = oQueFalta(painel({}));
    expect(f.colheita?.para).toBe('/safras?novo=1');
    expect(f.venda?.para).toBe('/safras?novo=1');
  });
  it('safra sem cultura: pedem a cultura', () => {
    const f = oQueFalta(painel({ safras: [safra(0)] }));
    expect(f.colheita?.para).toBe('/lavouras?novo=1');
    expect(f.venda?.para).toBe('/lavouras?novo=1');
  });
  it('com cultura e sem colheita: colheita liberada, venda pede colheita', () => {
    const f = oQueFalta(painel({ safras: [safra(1)] }));
    expect(f.colheita).toBeNull();
    expect(f.venda?.para).toBe('/colheitas?novo=1');
  });
  it('com colheita: tudo liberado', () => {
    const f = oQueFalta(painel({ safras: [safra(1)], porAnoDaColheita: [{ ano: 2026, colheitas: 1, receita: 0 }] }));
    expect(f).toEqual({ colheita: null, venda: null });
  });
});
