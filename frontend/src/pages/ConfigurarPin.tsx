import { useState } from 'react';
import { useAuth } from '../auth';
import { definirPin, lerPin, MINUTOS_FORA, pinValido, removerPin, TENTATIVAS } from '../lib/pin';
import { useAvisar } from '../ui/Toast';

function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

/** Liga, troca ou tira o PIN deste aparelho. */
export function ConfigurarPin() {
  const { sessao } = useAuth();
  const avisar = useAvisar();
  const usuarioId = sessao?.usuario.id;
  const s = armazenamento();
  const [ligado, setLigado] = useState(() => !!(s && usuarioId !== undefined && lerPin(s, usuarioId)));
  const [pin, setPin] = useState('');
  const [repetir, setRepetir] = useState('');
  const [erro, setErro] = useState('');

  if (!s || usuarioId === undefined) return null;

  const salvar = async () => {
    if (!pinValido(pin)) { setErro('Use de 4 a 6 números.'); return; }
    if (pin !== repetir) { setErro('Os dois PINs não são iguais.'); return; }
    await definirPin(s, usuarioId, pin);
    setPin(''); setRepetir(''); setErro(''); setLigado(true);
    avisar('PIN ligado neste aparelho.');
  };

  const numeros = (v: string) => v.replace(/\D/g, '').slice(0, 6);

  return (
    <>
      <div className="cabecalho-pagina"><h1>PIN do app</h1></div>
      <div className="cartao">
        <p>
          Com o PIN, o app pede os números ao abrir e quando fica mais de {MINUTOS_FORA} minutos fechado.
          Vale só para este aparelho. Depois de {TENTATIVAS} erros, o app sai da conta e apaga o que estava guardado aqui.
        </p>
        <form onSubmit={(e) => { e.preventDefault(); void salvar(); }} style={{ marginTop: 12 }}>
          <div className="campo">
            <label htmlFor="pin-novo">{ligado ? 'Novo PIN' : 'PIN'} (4 a 6 números)</label>
            <input id="pin-novo" type="password" inputMode="numeric" autoComplete="off" value={pin}
              onChange={(e) => setPin(numeros(e.target.value))} />
          </div>
          <div className="campo">
            <label htmlFor="pin-repetir">Repita o PIN</label>
            <input id="pin-repetir" type="password" inputMode="numeric" autoComplete="off" value={repetir}
              onChange={(e) => setRepetir(numeros(e.target.value))} />
          </div>
          {erro && <p className="aviso erro" role="alert">{erro}</p>}
          <button type="submit" className="btn cheio">{ligado ? 'Trocar PIN' : 'Ligar PIN'}</button>
        </form>
        {ligado && (
          <button type="button" className="btn secundario cheio" style={{ marginTop: 10 }}
            onClick={() => { removerPin(s); setLigado(false); avisar('PIN desligado.'); }}>
            Desligar PIN
          </button>
        )}
      </div>
    </>
  );
}
