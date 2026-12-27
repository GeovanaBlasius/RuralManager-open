import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useOpcoes } from '../lib/fontes';
import { api } from '../api/client';
import type { EstoqueColheita } from '../api/types';
import { dataBr, numero } from '../lib/formato';
import { Carregando, MensagemErro, Vazio } from '../ui/componentes';

export function Estoque() {
  const [safra, setSafra] = useState('');
  const safras = useOpcoes('safras');
  const q = useQuery({
    queryKey: ['estoque', safra],
    queryFn: () => api.get<EstoqueColheita[]>(`/api/relatorios/estoque${safra ? `?safraId=${safra}` : ''}`),
  });
  return (
    <>
      <div className="cabecalho-pagina"><h1>Estoque</h1></div>
      <p className="aviso">Estoque = colhido − vendido − outras saídas, por colheita.</p>
      <div className="campo">
        <label htmlFor="filtro-safra">Safra</label>
        <select id="filtro-safra" value={safra} onChange={(e) => setSafra(e.target.value)}>
          <option value="">Todas</option>
          {safras.opcoes.map((o) => <option key={o.valor} value={o.valor}>{o.rotulo}</option>)}
        </select>
      </div>
      {q.isLoading && <Carregando />}
      <MensagemErro erro={q.error} />
      {q.data && q.data.length === 0 && (
        <Vazio>
          <p>{safra ? 'Nenhuma colheita nesta safra.' : 'Nenhuma colheita registrada.'}</p>
          {!safra && <Link className="btn" to="/colheitas?novo=1">+ Registrar colheita</Link>}
        </Vazio>
      )}
      <div className="lista">
        {q.data?.map((e) => {
          const usado = e.colhido > 0 ? ((e.vendido + e.destinado) / e.colhido) * 100 : 0;
          return (
            <div key={e.colheitaId} className="cartao">
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                <strong>{e.produto} · {e.variedade}</strong>
                <strong>{numero(e.estoque)} {e.unidade}</strong>
              </div>
              <div className="sub" style={{ color: 'var(--texto-suave)', fontSize: '0.85rem' }}>
                Safra {e.safra} · colhido em {dataBr(e.dataColheita)}
              </div>
              <div className="barra" role="progressbar" aria-label="Quanto da colheita já saiu" aria-valuemin={0} aria-valuemax={100}
                aria-valuenow={Math.round(Math.min(100, usado))}><span style={{ width: `${Math.min(100, usado)}%` }} /></div>
              <div className="detalhes" style={{ display: 'flex', flexWrap: 'wrap', gap: '4px 12px', fontSize: '0.82rem', color: 'var(--texto-suave)', marginTop: 4 }}>
                <span>Colhido {numero(e.colhido)}</span><span>Vendido {numero(e.vendido)}</span><span>Outras saídas {numero(e.destinado)}</span>
              </div>
            </div>
          );
        })}
      </div>
    </>
  );
}
