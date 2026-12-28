import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiError } from '../api/client';
import type { Painel as PainelDados } from '../api/types';
import { useAuth } from '../auth';
import { moeda, numero } from '../lib/formato';
import { Carregando, Icones, MensagemErro, Metrica, tomDoValor } from '../ui/componentes';

type Falta = { texto: string; botao: string; para: string };

/**
 * Os tres botoes do Inicio ficam sempre na tela, na ordem do dia a dia. O gasto esta sempre ativo, porque
 * sempre tem gasto. Colheita e venda ficam em cinza enquanto falta o que elas precisam; ao tocar, um aviso
 * curto diz o que cadastrar antes e leva direto para la.
 */
export function oQueFalta(d: PainelDados): { colheita: Falta | null; venda: Falta | null } {
  const temSafra = d.safras.length > 0;
  const temCultura = d.safras.some((s) => s.culturas > 0);
  const temColheita = (d.porAnoDaColheita ?? []).length > 0;
  const safra: Falta = { texto: 'Cadastre a safra primeiro.', botao: 'Cadastrar safra', para: '/safras?novo=1' };
  const cultura: Falta = { texto: 'Cadastre a cultura plantada primeiro.', botao: 'Cadastrar cultura', para: '/lavouras?novo=1' };
  const colheita: Falta = { texto: 'Registre uma colheita primeiro.', botao: 'Registrar colheita', para: '/colheitas?novo=1' };
  const antesDaColheita = !temSafra ? safra : !temCultura ? cultura : null;
  return {
    colheita: antesDaColheita,
    venda: antesDaColheita ?? (temColheita ? null : colheita),
  };
}

function Lancar({ dados, primeiraVez }: { dados: PainelDados; primeiraVez: boolean }) {
  const falta = oQueFalta(dados);
  // Sem safra ou sem cultura, o passo que falta ja aparece aberto: e a primeira coisa que a pessoa precisa fazer.
  const [aviso, setAviso] = useState<Falta | null>(falta.colheita);
  const botoes = [
    { chave: 'gasto', para: '/gastos?novo=1', nome: 'Gasto', icone: Icones.gasto, falta: null },
    { chave: 'colheita', para: '/colheitas?novo=1', nome: 'Colheita', icone: Icones.colheita, falta: falta.colheita },
    { chave: 'venda', para: '/vendas?novo=1', nome: 'Venda', icone: Icones.venda, falta: falta.venda },
  ];
  return (
    <>
      <nav className={primeiraVez ? 'atalhos grandes' : 'atalhos'} aria-label="Lançar">
        {botoes.map((b) => b.falta ? (
          <button key={b.chave} type="button" className="atalho-cinza" aria-disabled="true"
            aria-describedby={aviso === b.falta ? 'aviso-inicio' : undefined}
            onClick={() => setAviso(b.falta)}>
            {b.icone}{b.nome}
          </button>
        ) : (
          <Link key={b.chave} to={b.para}>{b.icone}{b.nome}</Link>
        ))}
      </nav>
      {aviso && (
        <div id="aviso-inicio" className={primeiraVez ? 'passo-antes grande' : 'passo-antes'} role="status">
          {primeiraVez && <span className="icone-passo">{aviso.para.startsWith('/lavouras') ? Icones.cultura : Icones.safra}</span>}
          <p>{aviso.texto}</p>
          <Link className="btn pequeno" to={aviso.para}>{aviso.botao}</Link>
        </div>
      )}
    </>
  );
}

export function Painel() {
  const { sessao } = useAuth();
  const q = useQuery({ queryKey: ['painel'], queryFn: () => api.get<PainelDados>('/api/relatorios/painel') });
  const nome = sessao?.usuario.nome.split(' ')[0] ?? '';
  // Conta sem nenhuma safra: so os tres botoes, maiores, e o primeiro passo. Numeros zerados e lista vazia nao ajudam.
  const primeiraVez = q.data?.safras.length === 0;
  // Sem sinal os numeros nao vem (nada da API fica guardado no aparelho), mas lancar continua possivel.
  const semInternet = !q.data && q.error instanceof ApiError && q.error.status === 0;

  return (
    <>
      <div className="cabecalho-pagina"><h1>Olá, {nome}</h1></div>

      {q.isLoading && <Carregando />}
      {semInternet ? (
        <>
          <nav className="atalhos" aria-label="Lançar sem internet">
            <Link to="/gastos?novo=1">{Icones.gasto}Gasto</Link>
            <Link to="/colheitas?novo=1">{Icones.colheita}Colheita</Link>
          </nav>
          <div className="passo-antes" role="status">
            <p>Sem internet. Gasto e colheita ficam guardados no aparelho e vão sozinhos quando o sinal voltar.</p>
          </div>
        </>
      ) : <MensagemErro erro={q.error} />}

      {q.data && <Lancar dados={q.data} primeiraVez={primeiraVez} />}

      {q.data && (
        <div className="grade-metricas">
          <Metrica destaque rotulo="Resultado" valor={moeda(q.data.lucroTotal)} tom={tomDoValor(q.data.lucroTotal)} />
          <Metrica rotulo="Receita total" valor={moeda(q.data.receitaTotal)} />
          <Metrica rotulo="Custo total" valor={moeda(q.data.custoTotal)} />
          <Metrica rotulo="Safras" valor={String(q.data.totalSafras)} />
        </div>
      )}

      {q.data && !primeiraVez && (
        <>

          <h2 className="secao">Suas safras</h2>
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
