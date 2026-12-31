import { useQueryClient } from '@tanstack/react-query';
import { useCallback, useEffect, useState } from 'react';
import { api, EVENTO_API_ACORDANDO } from '../api/client';
import { useAuth } from '../auth';
import { CABECALHO_PROPRIEDADE } from '../lib/propriedadeEscolhida';
import { usePropriedade } from '../propriedade';
import { cofreDoAparelho } from '../lib/cofre';
import {
  descartar, diasRestantes, enviarFila, EVENTO_FILA, lerFila, type ItemFila,
} from '../lib/filaOffline';

function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

/**
 * Avisos de conexao no topo do app:
 *  - "servidor acordando" enquanto a API (hospedagem gratuita) liga e as chamadas sao repetidas sozinhas;
 *  - lancamentos feitos sem internet que aguardam envio, com envio automatico quando a rede volta.
 */
export function AvisosDeConexao() {
  const { sessao } = useAuth();
  const qc = useQueryClient();
  const usuarioId = sessao?.usuario.id;
  const [acordando, setAcordando] = useState(false);
  const [fila, setFila] = useState<ItemFila[]>([]);
  const [enviando, setEnviando] = useState(false);

  const recarregar = useCallback(() => {
    const s = armazenamento();
    if (!s || usuarioId === undefined) { setFila([]); return; }
    lerFila(s, cofreDoAparelho)
      .then((f) => setFila(f.filter((i) => i.usuarioId === usuarioId)))
      .catch(() => setFila([]));
  }, [usuarioId]);

  const enviar = useCallback(async () => {
    const s = armazenamento();
    if (!s || usuarioId === undefined || !navigator.onLine) return;
    const fila = await lerFila(s, cofreDoAparelho).catch(() => []);
    if (!fila.some((i) => i.usuarioId === usuarioId && !i.erro)) return;
    setEnviando(true);
    try {
      const r = await enviarFila(s, cofreDoAparelho, usuarioId,
        // Cada lancamento vai para a propriedade em que foi feito, mesmo que a pessoa tenha trocado depois.
        (caminho, corpo, chave, propriedadeId) => api.post(caminho, corpo, {
          'Idempotency-Key': chave,
          ...(propriedadeId !== undefined ? { [CABECALHO_PROPRIEDADE]: String(propriedadeId) } : {}),
        }));
      if (r.enviados > 0) await qc.invalidateQueries();
    } finally {
      setEnviando(false);
      recarregar();
    }
  }, [usuarioId, qc, recarregar]);

  useEffect(() => {
    const aoAcordar = (e: Event) => setAcordando((e as CustomEvent<boolean>).detail);
    window.addEventListener(EVENTO_API_ACORDANDO, aoAcordar);
    return () => window.removeEventListener(EVENTO_API_ACORDANDO, aoAcordar);
  }, []);

  useEffect(() => {
    recarregar();
    void enviar();
    const aoMudar = () => { recarregar(); void enviar(); };
    window.addEventListener(EVENTO_FILA, recarregar);
    window.addEventListener('online', aoMudar);
    const relogio = window.setInterval(() => void enviar(), 30_000);
    return () => {
      window.removeEventListener(EVENTO_FILA, recarregar);
      window.removeEventListener('online', aoMudar);
      window.clearInterval(relogio);
    };
  }, [recarregar, enviar]);

  const { propriedades } = usePropriedade();
  // Com mais de uma propriedade, o aviso diz em qual cada lancamento vai entrar.
  const rotulo = (i: ItemFila) => (propriedades.length > 1 && i.propriedadeNome ? `${i.rotulo} (${i.propriedadeNome})` : i.rotulo);
  const pendentes = fila.filter((i) => !i.erro);
  const recusados = fila.filter((i) => i.erro);

  return (
    <>
      {acordando && (
        <div className="aviso aviso-conexao" role="status">
          O servidor estava dormindo e está acordando. Isso leva até um minuto na primeira visita; vamos tentar de novo sozinhos.
        </div>
      )}
      {pendentes.length > 0 && (
        <div className="aviso aviso-conexao" role="status">
          {pendentes.length === 1 ? '1 lançamento aguardando envio' : `${pendentes.length} lançamentos aguardando envio`}:{' '}
          {pendentes.map(rotulo).join(', ')}.{' '}
          {Math.min(...pendentes.map((i) => diasRestantes(i))) <= 3 && (
            <>Se não enviar em {Math.min(...pendentes.map((i) => diasRestantes(i)))} dia(s), o aparelho apaga sozinho.{' '}</>
          )}
          {navigator.onLine
            ? <button type="button" className="btn secundario pequeno" disabled={enviando} onClick={() => void enviar()}>
                {enviando ? 'Enviando…' : 'Enviar agora'}
              </button>
            : 'Eles serão enviados quando a internet voltar.'}
        </div>
      )}
      {recusados.map((i) => (
        <div key={i.id} className="aviso erro" role="alert">
          O servidor não aceitou &quot;{rotulo(i)}&quot;: {i.erro} O lançamento continua guardado neste aparelho até você descartar.{' '}
          <button type="button" className="btn secundario pequeno"
            onClick={() => { const s = armazenamento(); if (s) void descartar(s, cofreDoAparelho, i.id); }}>
            Descartar
          </button>
        </div>
      ))}
    </>
  );
}
