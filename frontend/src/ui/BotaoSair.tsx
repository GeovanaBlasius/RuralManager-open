import { useState } from 'react';
import { useAuth } from '../auth';
import { pendentesDoAparelho } from '../lib/dadosLocais';

/**
 * Sair apaga deste aparelho tudo o que e da conta, inclusive lancamentos feitos sem internet que ainda nao
 * foram enviados. Se houver algum, pergunta antes: perder o gasto do dia por um toque errado nao pode.
 */
export function BotaoSair({ className, style }: { className: string; style?: React.CSSProperties }) {
  const { sessao, sair } = useAuth();
  const [pendentes, setPendentes] = useState<number | null>(null);
  const [saindo, setSaindo] = useState(false);

  const tentar = async () => {
    const n = sessao ? await pendentesDoAparelho(sessao.usuario.id) : 0;
    if (n > 0) setPendentes(n);
    else { setSaindo(true); await sair(); }
  };

  if (pendentes !== null) {
    return (
      <div className="aviso erro confirmar-saida" role="alertdialog" aria-labelledby="titulo-sair" style={style}>
        <p id="titulo-sair">
          {pendentes === 1 ? '1 lançamento ainda não foi enviado' : `${pendentes} lançamentos ainda não foram enviados`}.
          Se sair agora, {pendentes === 1 ? 'ele é apagado' : 'eles são apagados'} deste aparelho.
        </p>
        <div className="acoes-confirmar">
          <button type="button" className="btn secundario" onClick={() => setPendentes(null)}>Ficar</button>
          <button type="button" className="btn perigo" disabled={saindo} onClick={() => { setSaindo(true); void sair(); }}>
            Sair e apagar
          </button>
        </div>
      </div>
    );
  }
  return <button type="button" className={className} style={style} disabled={saindo} onClick={() => void tentar()}>Sair</button>;
}
