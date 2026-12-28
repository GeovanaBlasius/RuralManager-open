import { useEffect, useState, type ReactNode } from 'react';
import { useAuth } from '../auth';
import { conferirPin, lerPin, MINUTOS_FORA, TENTATIVAS } from '../lib/pin';
import { Icones } from './componentes';

function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

/** Com PIN ligado, o app abre trancado e tranca de novo depois de alguns minutos em segundo plano. */
export function BloqueioPin({ children }: { children: ReactNode }) {
  const { sessao, sair } = useAuth();
  const usuarioId = sessao?.usuario.id;
  const temPin = () => {
    const s = armazenamento();
    return !!(s && usuarioId !== undefined && lerPin(s, usuarioId));
  };
  const [travado, setTravado] = useState(temPin);
  const [pin, setPin] = useState('');
  const [erro, setErro] = useState('');
  const [conferindo, setConferindo] = useState(false);

  useEffect(() => {
    let saiuEm = 0;
    const aoMudar = () => {
      if (document.visibilityState === 'hidden') saiuEm = Date.now();
      else if (saiuEm && Date.now() - saiuEm >= MINUTOS_FORA * 60_000 && temPin()) setTravado(true);
    };
    document.addEventListener('visibilitychange', aoMudar);
    return () => document.removeEventListener('visibilitychange', aoMudar);
  });

  if (!travado || usuarioId === undefined) return <>{children}</>;

  const entrar = async () => {
    const s = armazenamento();
    if (!s) { setTravado(false); return; }
    setConferindo(true);
    const r = await conferirPin(s, usuarioId, pin);
    setConferindo(false);
    setPin('');
    if (r.certo) { setTravado(false); setErro(''); return; }
    if (r.restam === 0) { await sair(); return; }
    setErro(r.restam === 1
      ? 'PIN errado. Falta 1 tentativa: depois dela o app sai da conta e apaga os dados deste aparelho.'
      : `PIN errado. Restam ${r.restam} tentativas.`);
  };

  return (
    <div className="tela-pin" role="dialog" aria-modal="true" aria-labelledby="titulo-pin">
      <span className="icone-passo">{Icones.cadeado}</span>
      <h1 id="titulo-pin">Digite o PIN</h1>
      <form onSubmit={(e) => { e.preventDefault(); void entrar(); }}>
        <input id="pin" type="password" inputMode="numeric" pattern="\d*" maxLength={6} autoComplete="off"
          aria-label="PIN" autoFocus value={pin} onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))} />
        {erro && <p className="aviso erro" role="alert">{erro}</p>}
        <button type="submit" className="btn cheio" disabled={pin.length < 4 || conferindo}>Entrar</button>
      </form>
      <p className="dica">Esqueceu? Depois de {TENTATIVAS} erros o app sai da conta. Aí é só entrar com e-mail e senha.</p>
    </div>
  );
}
