import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth';
import { usePropriedade } from '../propriedade';
import { podeExcluirVendaOuSafra } from '../resources/permissoes';
import type { RelatorioSafra as Dados } from '../api/types';
import { baixarCsv, linhasDoRelatorio } from '../lib/exportar';
import { moeda, numero } from '../lib/formato';
import { Barras } from '../ui/graficos';
import { Carregando, Icones, MensagemErro, Metrica, tomDoValor } from '../ui/componentes';
import { useAvisar } from '../ui/Toast';
import { AvisoExclusao } from '../resources/CrudPagina';
import type { PreviaExclusao } from '../lib/exclusao';

export function RelatorioSafra() {
  const { id } = useParams();
  const { sessao } = useAuth();
  const { atual: propriedade, propriedades, permissoes } = usePropriedade();
  // Excluir a safra inteira e so do titular; o servidor tambem recusa o operador.
  const podeExcluir = podeExcluirVendaOuSafra(sessao?.usuario.perfil);
  const q = useQuery({
    queryKey: ['relatorio-safra', id], enabled: permissoes.verValores,
    queryFn: () => api.get<Dados>(`/api/relatorios/safras/${id}`),
  });
  const r = q.data;

  return (
    <>
      <div className="cabecalho-pagina">
        <h1>Safra {r?.rotulo ?? ''}</h1>
        <div className="acoes-relatorio">
          {r && (
            <>
              <button type="button" className="btn secundario pequeno"
                onClick={() => baixarCsv(
                  propriedades.length > 1 && propriedade ? `relatorio-${propriedade.nome}-safra-${r.rotulo}` : `relatorio-safra-${r.rotulo}`,
                  linhasDoRelatorio(r, propriedade?.nome))}>
                Baixar planilha (CSV)
              </button>
              <button type="button" className="btn secundario pequeno" onClick={() => window.print()}>
                Salvar em PDF
              </button>
            </>
          )}
          <Link className="btn secundario pequeno so-computador" to="/">← Início</Link>
        </div>
      </div>
      {!permissoes.verValores && (
        <p className="aviso" role="status">O titular não liberou ver os valores desta propriedade, então o relatório fica escondido.</p>
      )}
      {q.isLoading && <Carregando />}
      <MensagemErro erro={q.error} />
      {r && (
        <>
          {propriedade && <p className="propriedade-do-relatorio">Propriedade: <strong>{propriedade.nome}</strong></p>}
          <p className="dica-grafico">
            {r.anosDaColheita.length
              ? `Ano oficial, pela data da colheita: ${r.anosDaColheita.join(' e ')}.`
              : 'Ainda sem colheita. O ano oficial vai ser o ano em que a colheita for feita.'}
          </p>
          <div className="grade-metricas">
            <Metrica destaque rotulo="Resultado" valor={moeda(r.lucro)} tom={tomDoValor(r.lucro)} />
            <Metrica rotulo="Receita" valor={moeda(r.receitaTotal)} />
            <Metrica rotulo="Custo total" valor={moeda(r.custoTotal)} />
            <Metrica rotulo="Margem" valor={`${numero(r.margemPercentual, 1)}%`} tom={tomDoValor(r.margemPercentual)} />
          </div>
          <div className="aviso">
            Custos gerais da safra (sem cultura): <strong>{moeda(r.custoGeral)}</strong>. Eles entram no custo total e no resultado,
            mas não são divididos entre as culturas abaixo.
          </div>

          <NestaSafra id={id!} />

          <h2 className="secao">Gráficos</h2>
          <div className="cartao">
            <Barras
              titulo="Resultado (lucro) por cultura"
              vazio="Nenhuma cultura nesta safra."
              itens={r.culturas.map((c) => ({ rotulo: `${c.produto} · ${c.variedade}`, valor: c.lucro, texto: moeda(c.lucro) }))}
            />
            <Barras
              titulo="Gastos por categoria"
              vazio="Nenhum gasto lançado."
              itens={r.gastosPorCategoria.map((g) => ({ rotulo: g.categoria, valor: g.total, texto: `${moeda(g.total)} · ${numero(g.percentual, 1)}%` }))}
            />
          </div>

          <h2 className="secao">Por cultura</h2>
          <div className="lista">
            {r.culturas.map((c) => (
              <div key={c.culturaId} className="cartao">
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                  <strong>{c.produto} · {c.variedade}</strong>
                  <span className={c.lucro >= 0 ? 'positivo' : 'negativo'}><strong>{moeda(c.lucro)}</strong></span>
                </div>
                <div className="linha-par"><span>Área</span><span>{numero(c.areaHa)} ha</span></div>
                <div className="linha-par">
                  <span>Produtividade</span>
                  <span>{c.produtividadeKgHa === null ? 'sem peso definido' : `${numero(c.produtividadeKgHa)} kg/ha`}</span>
                </div>
                <div className="linha-par"><span>Custo direto</span><span>{moeda(c.custo)} ({moeda(c.custoPorHa)}/ha)</span></div>
                <div className="linha-par"><span>Receita</span><span>{moeda(c.receita)} ({moeda(c.receitaPorHa)}/ha)</span></div>
                <div className="linha-par"><span>Retorno sobre o custo</span><span>{c.roiPercentual === null ? '—' : `${numero(c.roiPercentual, 1)}%`}</span></div>
              </div>
            ))}
          </div>

          <h2 className="secao">Gastos por categoria</h2>
          <div className="cartao">
            {r.gastosPorCategoria.length === 0 && <p>Nenhum gasto lançado.</p>}
            {r.gastosPorCategoria.map((g) => (
              <div key={g.categoria} style={{ marginBottom: 10 }}>
                <div className="linha-par"><span>{g.categoria}</span><span>{moeda(g.total)} · {numero(g.percentual, 1)}%</span></div>
                <div className="barra"><span style={{ width: `${Math.min(100, g.percentual)}%` }} /></div>
              </div>
            ))}
          </div>

          {podeExcluir && <ExcluirSafra id={id!} />}
        </>
      )}
    </>
  );
}

/** Tudo o que esta ligado a safra, com atalho para cada lista ja filtrada. */
function NestaSafra({ id }: { id: string }) {
  const q = useQuery({ queryKey: ['exclusao', `/api/safras/${id}/exclusao`], queryFn: () => api.get<PreviaExclusao>(`/api/safras/${id}/exclusao`) });
  if (!q.data) return null;
  const d = q.data;
  const vendas = d.vendasApagadas + d.vendasAlteradas;
  const linhas = [
    { rotulo: 'Culturas plantadas', n: d.culturas, para: `/lavouras?safraId=${id}`, icone: Icones.cultura },
    { rotulo: 'Gastos', n: d.gastos, para: `/gastos?safraId=${id}`, icone: Icones.gasto },
    { rotulo: 'Colheitas', n: d.colheitas, para: '/colheitas', icone: Icones.colheita },
    { rotulo: 'Vendas', n: vendas, para: '/vendas', icone: Icones.venda },
  ];
  return (
    <>
      <h2 className="secao">Nesta safra</h2>
      <div className="lista lista-nesta-safra">
        {linhas.map((l) => (
          <Link key={l.rotulo} to={l.para} className="item nesta-safra" style={{ textDecoration: 'none', color: 'inherit' }}>
            <span className="icone-linha">{l.icone}</span>
            <div className="corpo"><div className="titulo">{l.rotulo}</div></div>
            <div className="destaque">{l.n}</div>
          </Link>
        ))}
      </div>
    </>
  );
}

function ExcluirSafra({ id }: { id: string }) {
  const [confirmando, setConfirmando] = useState(false);
  const qc = useQueryClient();
  const navegar = useNavigate();
  const avisar = useAvisar();
  const excluir = useMutation({
    mutationFn: () => api.del(`/api/safras/${id}`),
    onSuccess: async () => {
      avisar('Safra excluída, com tudo o que era dela.');
      await qc.invalidateQueries();
      navegar('/');
    },
  });
  return (
    <div className="zona-excluir">
      {!confirmando ? (
        <button type="button" className="btn perigo cheio" onClick={() => setConfirmando(true)}>Excluir safra</button>
      ) : (
        <>
          <AvisoExclusao caminho={`/api/safras/${id}/exclusao`} singular="safra" feminino />
          <MensagemErro erro={excluir.error} />
          <button type="button" className="btn perigo cheio" disabled={excluir.isPending} onClick={() => excluir.mutate()}>
            {excluir.isPending ? 'Excluindo…' : 'Excluir tudo'}
          </button>
          <button type="button" className="btn secundario cheio" onClick={() => setConfirmando(false)}>Cancelar</button>
        </>
      )}
    </div>
  );
}
