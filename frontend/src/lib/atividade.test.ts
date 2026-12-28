import { describe, expect, it } from 'vitest';
import { quandoFoi, quemFez, type EventoAtividade } from './atividade';

describe('atividade da conta', () => {
  const agora = new Date(2026, 11, 28, 20, 0);

  it('mostra hoje, ontem ou a data', () => {
    expect(quandoFoi(new Date(2026, 11, 28, 18, 30).toISOString(), agora)).toBe('Hoje às 18:30');
    expect(quandoFoi(new Date(2026, 11, 27, 9, 5).toISOString(), agora)).toBe('Ontem às 09:05');
    expect(quandoFoi(new Date(2026, 11, 20, 10, 0).toISOString(), agora)).toBe('20/12/2026 às 10:00');
    expect(quandoFoi('nao e data', agora)).toBe('');
  });

  it('diz quem fez', () => {
    const base: EventoAtividade = { quando: '', tipo: 'LOGIN', descricao: 'Entrou na conta', sucesso: true, quem: 'Ana', foiVoce: false };
    expect(quemFez(base)).toBe('Ana');
    expect(quemFez({ ...base, foiVoce: true })).toBe('Você');
    expect(quemFez({ ...base, quem: null })).toBeNull();
  });
});
