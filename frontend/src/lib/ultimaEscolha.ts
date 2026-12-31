/**
 * Lembra a ultima safra (e cultura) usada num lancamento, para o proximo formulario ja vir com ela.
 * Quem lanca gasto no campo quase sempre esta na mesma safra: isso poupa um toque e um erro por lancamento.
 * Guarda so o id, por usuario e por propriedade, neste aparelho (a safra de uma propriedade nao serve na outra).
 */
// A unidade tambem: quem colhe cebola em caixa registra caixa todo dia.
const CAMPOS_LEMBRADOS = ['safraId', 'unidadeMedidaId'] as const;
type Armazenamento = Pick<Storage, 'getItem' | 'setItem'>;

const chave = (usuarioId: number, propriedadeId: number | null | undefined, campo: string) =>
  `rm:ultima:${usuarioId}:${propriedadeId ?? '_'}:${campo}`;

export function lembrarEscolhas(
  arm: Armazenamento, usuarioId: number, valores: Record<string, string>, propriedadeId?: number | null,
): void {
  for (const c of CAMPOS_LEMBRADOS) {
    const v = valores[c];
    if (!v) continue;
    try {
      arm.setItem(chave(usuarioId, propriedadeId, c), v);
    } catch {
      // armazenamento cheio ou bloqueado: so nao lembra
    }
  }
}

/**
 * Valores para pre-preencher um formulario novo. O filtro escolhido na tela vale mais do que a lembranca;
 * campos que o formulario nao tem sao ignorados.
 */
export function valoresSugeridos(
  arm: Pick<Storage, 'getItem'>, usuarioId: number, camposDoFormulario: string[], filtro?: { parametro: string; valor: string },
  propriedadeId?: number | null,
): Record<string, string> {
  const r: Record<string, string> = {};
  for (const c of CAMPOS_LEMBRADOS) {
    if (!camposDoFormulario.includes(c)) continue;
    try {
      const v = arm.getItem(chave(usuarioId, propriedadeId, c));
      if (v) r[c] = v;
    } catch {
      // ignora
    }
  }
  if (filtro?.valor && camposDoFormulario.includes(filtro.parametro)) r[filtro.parametro] = filtro.valor;
  return r;
}
