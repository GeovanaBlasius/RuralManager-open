import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { Painel as PainelDados, ProdutividadeSafra } from '../api/types';
import { Barras } from '../ui/graficos';
import { useAuth } from '../auth';
import { moeda, numero } from '../lib/formato';
import { Carregando, Icones, MensagemErro, Metrica, tomDoValor, Vazio } from '../ui/componentes';

/** Produtividade (kg por hectare) de cada produto ao longo das safras, para ver se esta melhorando. */
function Produtividade() {
  const q = useQuery({
    queryKey: ['produtividade'],
    queryFn: () => api.get<ProdutividadeSafra[]>('/api/relatorios/produtividade'),
  });
  if (!q.data || q.data.length === 0) return null;
  const porProduto = new Map<string, ProdutividadeSafra[]>();
  for (const p of q.data) porProduto.set(p.produto, [...(porProduto.get(p.produto) ?? []), p]);
  return (
    <>
      <h2 className="secao">Produtividade entre safras</h2>
      <div className="cartao">
        {[...porProduto.entries()].map(([produto, linhas]) => (
          <Barras
            key={produto}
            titulo={`${produto} (kg por hectare)`}
            itens={linhas.map((l) => ({ rotulo: `Safra ${l.safra}`, valor: l.produtividadeKgHa, texto: `${numero(l.produtividadeKgHa)} kg/ha` }))}
          />
        ))}
        <p className="dica-grafico">Só entram culturas cujas colheitas estão em unidades com peso (saca, quilo, tonelada).</p>
      </div>
    </>
  );
}

export function Painel() {
  const { sessao } = useAuth();
  const q = useQuery({ queryKey: ['painel'], queryFn: () => api.get<PainelDados>('/api/relatorios/painel') });
  const nome = sessao?.usuario.nome.split(' ')[0] ?? '';

  return (
    <>
      <div className="cabecalho-pagina"><h1>Olá, {nome}</h1></div>

      <nav className="atalhos" aria-label="Lançamentos rápidos">
        <Link to="/gastos?novo=1">{Icones.gasto}Lançar gasto</Link>
        <Link to="/colheitas?novo=1">{Icones.colheita}Registrar colheita</Link>
        <Link to="/vendas?novo=1">{Icones.venda}Registrar venda</Link>
      </nav>
      <div className="atalhos-secundarios">
        <Link className="btn secundario pequeno" to="/safras?novo=1">+ Nova safra</Link>
        <Link className="btn secundario pequeno" to="/lavouras?novo=1">+ Nova cultura</Link>
        <Link className="btn secundario pequeno" to="/estoque">Ver estoque</Link>
      </div>

      {q.isLoading && <Carregando />}
      <MensagemErro erro={q.error} />

      {q.data && (
        <>
          <div className="grade-metricas">
            <Metrica rotulo="Receita total" valor={moeda(q.data.receitaTotal)} />
            <Metrica rotulo="Custo total" valor={moeda(q.data.custoTotal)} />
            <Metrica rotulo="Resultado" valor={moeda(q.data.lucroTotal)} tom={tomDoValor(q.data.lucroTotal)} />
            <Metrica rotulo="Safras" valor={String(q.data.totalSafras)} />
          </div>

          <Produtividade />

          {q.data.porAnoDaColheita.length > 0 && (
            <>
              <h2 className="secao">Por ano da colheita</h2>
              <p className="dica-grafico">O ano oficial é o ano em que cada colheita foi feita.</p>
              <div className="lista">
                {q.data.porAnoDaColheita.map((a) => (
                  <div key={a.ano} className="item">
                    <div className="corpo">
                      <div className="titulo">{a.ano}</div>
                      <div className="detalhes"><span>{a.colheitas} colheita(s)</span></div>
                    </div>
                    <div className="destaque">{moeda(a.receita)}</div>
                  </div>
                ))}
              </div>
            </>
          )}

          <h2 className="secao">Suas safras</h2>
          {q.data.safras.length === 0 && (
            <Vazio>
              <p>Ainda não tem nenhuma safra. Comece por ela: depois você cadastra o que plantou, os gastos e as colheitas.</p>
              <Link className="btn" to="/safras?novo=1">Cadastrar a primeira safra</Link>
            </Vazio>
          )}
          <div className="lista">
            {q.data.safras.map((s) => (
              <Link key={s.safraId} to={`/safras/${s.safraId}/relatorio`} className="item" style={{ textDecoration: 'none', color: 'inherit' }}>
                <div className="corpo">
                  <div className="titulo">Safra {s.rotulo}</div>
                  <div className="detalhes">
                    <span>{s.culturas} cultura(s)</span><span>{numero(s.areaHa)} ha</span>
                    <span>Custo {moeda(s.custo)}</span><span>Receita {moeda(s.receita)}</span>
                  </div>
                </div>
                <div className={`destaque ${s.lucro >= 0 ? 'positivo' : 'negativo'}`}>{moeda(s.lucro)}</div>
              </Link>
            ))}
          </div>
        </>
      )}
    </>
  );
}
