/** Texto de quando aconteceu, no horario do aparelho: "Hoje às 18:30", "Ontem às 09:05" ou "26/12/2026 às 10:00". */
export function quandoFoi(iso: string, agora: Date = new Date()): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  const hora = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
  const dia = (x: Date) => new Date(x.getFullYear(), x.getMonth(), x.getDate()).getTime();
  const diferenca = Math.round((dia(agora) - dia(d)) / 86_400_000);
  if (diferenca === 0) return `Hoje às ${hora}`;
  if (diferenca === 1) return `Ontem às ${hora}`;
  const data = `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}/${d.getFullYear()}`;
  return `${data} às ${hora}`;
}

export interface EventoAtividade {
  quando: string;
  tipo: string;
  descricao: string;
  sucesso: boolean;
  quem: string | null;
  foiVoce: boolean;
}

/** Quem fez: "Você", o nome de alguém da equipe, ou nada quando nao se sabe. */
export function quemFez(e: EventoAtividade): string | null {
  if (e.foiVoce) return 'Você';
  return e.quem;
}
