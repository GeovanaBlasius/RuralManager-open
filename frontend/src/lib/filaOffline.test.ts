import { beforeEach, describe, expect, it } from 'vitest';
import { ApiError } from '../api/client';
import { criarCofre, novaChave, type Cofre } from './cofre';
import {
  apagarFila, CHAVE_FILA, CHAVE_FILA_ANTIGA, descartar, diasRestantes, enfileirar, enviarFila, lerFila, PRAZO_DIAS,
  type Armazenamento,
} from './filaOffline';

function memoria(): Armazenamento & { dados: Map<string, string> } {
  const dados = new Map<string, string>();
  return { dados, getItem: (k) => dados.get(k) ?? null, setItem: (k, v) => void dados.set(k, v), removeItem: (k) => void dados.delete(k) };
}

function cofreDeTeste(): Cofre {
  let chave: Promise<CryptoKey> | null = null;
  return criarCofre(() => (chave ??= novaChave()), async () => { chave = null; });
}

describe('fila offline', () => {
  let s: ReturnType<typeof memoria>;
  let c: Cofre;
  beforeEach(() => { s = memoria(); c = cofreDeTeste(); });

  const item = (usuarioId: number, rotulo: string) => ({ usuarioId, caminho: '/api/gastos', corpo: { rotulo }, rotulo });

  it('envia em ordem, com uma chave por item, e esvazia a fila', async () => {
    await enfileirar(s, c, item(1, 'A'));
    await enfileirar(s, c, item(1, 'B'));
    const enviados: string[] = [];
    const chaves: string[] = [];
    const r = await enviarFila(s, c, 1, async (_c, corpo, chave) => {
      enviados.push((corpo as { rotulo: string }).rotulo); chaves.push(chave);
    });
    expect(enviados).toEqual(['A', 'B']);
    expect(new Set(chaves).size).toBe(2);
    expect(r).toEqual({ enviados: 2, recusados: 0, interrompido: false });
    expect(await lerFila(s, c)).toHaveLength(0);
    expect(s.dados.has(CHAVE_FILA)).toBe(false);
  });

  it('guarda cifrado: nada do lançamento aparece em texto no armazenamento', async () => {
    await enfileirar(s, c, item(1, 'Adubo do João'));
    const bruto = [...s.dados.values()].join('');
    expect(bruto).not.toContain('Adubo');
    expect(bruto).not.toContain('/api/gastos');
  });

  it('sem a chave (saiu da conta), o que estava guardado não pode ser lido', async () => {
    await enfileirar(s, c, item(1, 'A'));
    await c.esquecerChave();
    expect(await lerFila(s, c)).toEqual([]);
  });

  it('migra a fila antiga em texto aberto e apaga o texto', async () => {
    s.setItem(CHAVE_FILA_ANTIGA, JSON.stringify([{ ...item(1, 'velho'), id: 'x', criadoEm: new Date().toISOString() }]));
    expect((await lerFila(s, c)).map((i) => i.rotulo)).toEqual(['velho']);
    expect(s.dados.has(CHAVE_FILA_ANTIGA)).toBe(false);
    expect(s.dados.get(CHAVE_FILA)).not.toContain('velho');
  });

  it(`apaga o que ficou mais de ${PRAZO_DIAS} dias sem enviar`, async () => {
    const a = await enfileirar(s, c, item(1, 'A'));
    const depois = Date.parse(a.criadoEm) + (PRAZO_DIAS + 1) * 86_400_000;
    expect(diasRestantes(a)).toBe(PRAZO_DIAS);
    expect(await lerFila(s, c, depois)).toHaveLength(0);
  });

  it('não envia lançamento de outra conta', async () => {
    await enfileirar(s, c, item(2, 'de outro usuário'));
    const r = await enviarFila(s, c, 1, async () => { throw new Error('não deveria enviar'); });
    expect(r.enviados).toBe(0);
    expect(await lerFila(s, c)).toHaveLength(1);
  });

  it('marca como recusado (sem apagar) quando o servidor rejeita o dado', async () => {
    await enfileirar(s, c, item(1, 'ruim'));
    const r = await enviarFila(s, c, 1, async () => { throw new ApiError(422, 'Data futura'); });
    expect(r.recusados).toBe(1);
    expect((await lerFila(s, c))[0].erro).toBe('Data futura');
    const r2 = await enviarFila(s, c, 1, async () => { throw new Error('não deveria reenviar'); });
    expect(r2.enviados).toBe(0);
  });

  it('para e mantém tudo quando a conexão cai, para tentar de novo depois', async () => {
    await enfileirar(s, c, item(1, 'A'));
    await enfileirar(s, c, item(1, 'B'));
    const r = await enviarFila(s, c, 1, async () => { throw new ApiError(0, 'Sem conexão'); });
    expect(r.interrompido).toBe(true);
    expect(await lerFila(s, c)).toHaveLength(2);
  });

  it('lançamentos feitos ao mesmo tempo não se apagam', async () => {
    await Promise.all([enfileirar(s, c, item(1, 'A')), enfileirar(s, c, item(1, 'B')), enfileirar(s, c, item(1, 'C'))]);
    expect(await lerFila(s, c)).toHaveLength(3);
  });

  it('cada lançamento vai para a propriedade em que foi feito', async () => {
    await enfileirar(s, c, { ...item(1, 'no Sítio'), propriedadeId: 10, propriedadeNome: 'Sítio' });
    await enfileirar(s, c, { ...item(1, 'na Chácara'), propriedadeId: 20, propriedadeNome: 'Chácara' });
    await enfileirar(s, c, item(1, 'de antes')); // feito antes das várias propriedades: vai para a padrão
    const destinos: (number | undefined)[] = [];
    await enviarFila(s, c, 1, async (_c, _corpo, _chave, propriedadeId) => { destinos.push(propriedadeId); });
    expect(destinos).toEqual([10, 20, undefined]);
  });

  it('lançamento recusado por falta de acesso à propriedade fica guardado, mesmo depois do prazo', async () => {
    const a = await enfileirar(s, c, { ...item(1, 'gasto'), propriedadeId: 10 });
    await enviarFila(s, c, 1, async () => { throw new ApiError(404, 'Você não tem acesso a esta propriedade, ou ela foi excluída.', {}, 'PROPRIEDADE_SEM_ACESSO'); });
    const depois = Date.parse(a.criadoEm) + (PRAZO_DIAS + 5) * 86_400_000;
    const fila = await lerFila(s, c, depois);
    expect(fila).toHaveLength(1);
    expect(fila[0].erro).toContain('não tem acesso');
    expect(fila[0].propriedadeId).toBe(10);
  });

  it('permite descartar um item e apagar tudo', async () => {
    const a = await enfileirar(s, c, item(1, 'A'));
    await enfileirar(s, c, item(1, 'B'));
    await descartar(s, c, a.id);
    expect(await lerFila(s, c)).toHaveLength(1);
    apagarFila(s);
    expect(s.dados.size).toBe(0);
  });
});
