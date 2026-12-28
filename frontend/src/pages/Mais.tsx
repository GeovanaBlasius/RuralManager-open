import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth';
import { BotaoSair } from '../ui/BotaoSair';
import { LINKS_SECUNDARIOS } from '../ui/Layout';
import { CampoForm, CampoSenha, Icones, MensagemErro } from '../ui/componentes';
import { lerTema, salvarTema, type Tema } from '../lib/tema';

interface EventoInstalacao extends Event {
  prompt: () => Promise<void>;
}

/** So aparece onde a API libera (RM_DEMO_HABILITADO): carrega os dados de exemplo. */
function DadosDeDemonstracao() {
  const qc = useQueryClient();
  const estado = useQuery({ queryKey: ['demo'], queryFn: () => api.get<{ habilitado: boolean; jaCarregado: boolean }>('/api/demo') });
  const carregar = useMutation({
    mutationFn: () => api.post<{ carregou: boolean; mensagem: string }>('/api/demo/carregar', { confirmar: true }),
    onSuccess: async () => { await qc.invalidateQueries(); },
  });

  if (!estado.data?.habilitado) return null;
  function pedir() {
    if (window.confirm('Carregar os dados de exemplo nesta conta? Eles se somam aos que já existem.')) carregar.mutate();
  }

  return (
    <div className="cartao" style={{ marginTop: 18 }}>
      <h2>Dados de demonstração</h2>
      <p style={{ marginTop: 6 }}>Carrega dados de exemplo (safras, culturas, colheitas, gastos, clientes e vendas).</p>
      <MensagemErro erro={carregar.error} />
      {carregar.data && <p style={{ marginTop: 8, color: 'var(--verde-escuro)' }}>{carregar.data.mensagem}</p>}
      <button type="button" className="btn cheio" style={{ marginTop: 10 }}
        disabled={carregar.isPending || estado.data.jaCarregado} onClick={pedir}>
        {estado.data.jaCarregado ? 'Já carregados nesta conta' : carregar.isPending ? 'Carregando…' : 'Carregar dados de exemplo'}
      </button>
    </div>
  );
}

function Aparencia() {
  const [tema, setTema] = useState<Tema>(lerTema);
  const opcoes: { valor: Tema; rotulo: string }[] = [
    { valor: 'escuro', rotulo: 'Escuro' },
    { valor: 'claro', rotulo: 'Claro (sol)' },
    { valor: 'auto', rotulo: 'Do aparelho' },
  ];
  return (
    <div className="cartao" style={{ marginTop: 18 }}>
      <h2>Aparência</h2>
      <p style={{ marginTop: 6, color: 'var(--texto-suave)' }}>O tema claro é mais fácil de ler no sol, na lavoura.</p>
      <div className="escolha-tema" role="group" aria-label="Tema">
        {opcoes.map((o) => (
          <button key={o.valor} type="button" aria-pressed={tema === o.valor}
            onClick={() => { setTema(o.valor); salvarTema(o.valor); }}>{o.rotulo}</button>
        ))}
      </div>
    </div>
  );
}

/**
 * Senha e aparelhos, para qualquer perfil: trocar a propria senha (os outros aparelhos saem da conta) e
 * sair de todos os aparelhos de uma vez, por exemplo depois de perder o celular.
 */
function SenhaEAparelhos() {
  const { trocarSenha, sairDeTodos } = useAuth();
  const [abrindo, setAbrindo] = useState<'senha' | 'sair' | null>(null);
  const [atual, setAtual] = useState('');
  const [nova, setNova] = useState('');
  const [repetida, setRepetida] = useState('');
  const [erroLocal, setErroLocal] = useState<string | null>(null);
  const [trocou, setTrocou] = useState(false);

  const trocar = useMutation({
    mutationFn: () => trocarSenha(atual, nova),
    onSuccess: () => { setTrocou(true); setAbrindo(null); setAtual(''); setNova(''); setRepetida(''); },
  });
  const sair = useMutation({ mutationFn: () => sairDeTodos() });

  function enviar() {
    setErroLocal(null);
    if (nova.length < 8) return setErroLocal('A nova senha precisa ter pelo menos 8 caracteres.');
    if (nova !== repetida) return setErroLocal('A confirmação não é igual à nova senha.');
    trocar.mutate();
  }

  return (
    <div className="cartao" style={{ marginTop: 18 }}>
      <h2>Senha e aparelhos</h2>
      {trocou && <p className="aviso" role="status" style={{ marginTop: 10 }}>Senha trocada. Os outros aparelhos saíram da conta; este continua.</p>}

      {abrindo === 'senha' ? (
        <form style={{ marginTop: 12 }} onSubmit={(e) => { e.preventDefault(); enviar(); }}>
          <CampoForm id="senha-atual" rotulo="Senha atual">
            <CampoSenha id="senha-atual" value={atual} onChange={(e) => setAtual(e.target.value)} autoComplete="current-password" />
          </CampoForm>
          <CampoForm id="senha-nova" rotulo="Nova senha (mínimo 8 caracteres)">
            <CampoSenha id="senha-nova" value={nova} onChange={(e) => setNova(e.target.value)} autoComplete="new-password" />
          </CampoForm>
          <CampoForm id="senha-repetida" rotulo="Repita a nova senha">
            <CampoSenha id="senha-repetida" value={repetida} onChange={(e) => setRepetida(e.target.value)} autoComplete="new-password" />
          </CampoForm>
          {erroLocal && <div className="aviso erro" role="alert">{erroLocal}</div>}
          <MensagemErro erro={trocar.error} />
          <p style={{ marginTop: 8, color: 'var(--texto-suave)' }}>Ao trocar, a conta sai dos outros aparelhos. Este continua conectado.</p>
          <button type="submit" className="btn cheio" style={{ marginTop: 10 }} disabled={trocar.isPending || !atual || !nova || !repetida}>
            {trocar.isPending ? 'Trocando…' : 'Trocar senha'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }}
            onClick={() => { setAbrindo(null); setErroLocal(null); setAtual(''); setNova(''); setRepetida(''); }}>
            Cancelar
          </button>
        </form>
      ) : abrindo === 'sair' ? (
        <div style={{ marginTop: 12 }}>
          <p>
            A conta sai de todos os aparelhos, inclusive deste, e cada um vai pedir a senha de novo.
            Lançamentos feitos sem internet que ainda não foram enviados ficam guardados neste aparelho e vão depois que você entrar.
          </p>
          <MensagemErro erro={sair.error} />
          <button type="button" className="btn perigo cheio" style={{ marginTop: 10 }} disabled={sair.isPending} onClick={() => sair.mutate()}>
            {sair.isPending ? 'Saindo…' : 'Sair de todos os aparelhos'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={() => setAbrindo(null)}>Cancelar</button>
        </div>
      ) : (
        <>
          <p style={{ marginTop: 6, color: 'var(--texto-suave)' }}>
            Perdeu o celular ou acha que alguém sabe a sua senha? Troque a senha ou saia de todos os aparelhos.
          </p>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 10 }} onClick={() => { setTrocou(false); setAbrindo('senha'); }}>
            Trocar senha
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={() => { setTrocou(false); setAbrindo('sair'); }}>
            Sair de todos os aparelhos
          </button>
        </>
      )}
    </div>
  );
}

/** Direitos do titular (LGPD): baixar tudo o que a conta guarda e excluir a conta. So o produtor. */
function SeusDados() {
  const { sessao, sair } = useAuth();
  const [confirmando, setConfirmando] = useState(false);
  const [senha, setSenha] = useState('');
  const baixar = useMutation({
    mutationFn: () => api.get<unknown>('/api/conta/dados'),
    onSuccess: (dados) => {
      const blob = new Blob([JSON.stringify(dados, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'ruralmanager-meus-dados.json';
      a.click();
      URL.revokeObjectURL(url);
    },
  });
  const excluir = useMutation({
    mutationFn: () => api.post<void>('/api/conta/excluir', { senha }),
    onSuccess: () => sair(),
  });

  if (sessao?.usuario.perfil !== 'PRODUTOR') return null;

  return (
    <div className="cartao" style={{ marginTop: 18 }}>
      <h2>Seus dados</h2>
      <p style={{ marginTop: 6 }}>
        Baixe uma cópia de tudo o que a sua conta guarda ou exclua a conta. Veja a{' '}
        <Link to="/privacidade">Política de privacidade</Link>.
      </p>
      <MensagemErro erro={baixar.error} />
      <button type="button" className="btn secundario cheio" style={{ marginTop: 10 }}
        disabled={baixar.isPending} onClick={() => baixar.mutate()}>
        {baixar.isPending ? 'Preparando…' : 'Baixar meus dados'}
      </button>
      {!confirmando ? (
        <button type="button" className="btn perigo cheio" style={{ marginTop: 10 }} onClick={() => setConfirmando(true)}>
          Excluir minha conta
        </button>
      ) : (
        <form style={{ marginTop: 12 }} onSubmit={(e) => { e.preventDefault(); excluir.mutate(); }}>
          <p>
            Isso apaga a conta, a equipe e todos os lançamentos (safras, colheitas, gastos, vendas e clientes).
            Não dá para desfazer. Digite a sua senha para confirmar.
          </p>
          <div style={{ marginTop: 10 }}>
            <CampoForm id="senha-excluir" rotulo="Senha">
              <CampoSenha id="senha-excluir" value={senha} onChange={(e) => setSenha(e.target.value)}
                autoComplete="current-password" />
            </CampoForm>
          </div>
          <MensagemErro erro={excluir.error} />
          <button type="submit" className="btn perigo cheio" style={{ marginTop: 10 }} disabled={excluir.isPending || !senha}>
            {excluir.isPending ? 'Excluindo…' : 'Excluir tudo de vez'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }}
            onClick={() => { setConfirmando(false); setSenha(''); }}>
            Cancelar
          </button>
        </form>
      )}
    </div>
  );
}

export function Mais() {
  const { sessao } = useAuth();
  const [instalar, setInstalar] = useState<EventoInstalacao | null>(null);

  useEffect(() => {
    const aoOferecer = (e: Event) => {
      e.preventDefault();
      setInstalar(Object.assign(e, { prompt: (e as unknown as { prompt: () => Promise<void> }).prompt }) as EventoInstalacao);
    };
    window.addEventListener('beforeinstallprompt', aoOferecer);
    return () => window.removeEventListener('beforeinstallprompt', aoOferecer);
  }, []);

  const emStandalone = window.matchMedia('(display-mode: standalone)').matches;
  const ios = /iphone|ipad|ipod/i.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  const android = /android/i.test(navigator.userAgent);

  const grupos = ['Cadastros', 'Operação', 'Conta'] as const;

  return (
    <>
      <div className="cabecalho-pagina"><h1>Mais</h1></div>
      {grupos.map((grupo) => (
        <div key={grupo}>
          <h2 className="secao">{grupo}</h2>
          <div className="lista">
            {LINKS_SECUNDARIOS.filter((l) => l.grupo === grupo).map((l) => (
              <Link key={l.para} to={l.para} className="item" style={{ textDecoration: 'none', color: 'inherit' }}>
                <span style={{ width: 24, height: 24, color: 'var(--verde)' }}>{l.icone}</span>
                <div className="corpo"><div className="titulo">{l.rotulo}</div></div>
              </Link>
            ))}
            {grupo === 'Conta' && sessao?.usuario.perfil === 'PRODUTOR' && (
              <Link to="/equipe" className="item" style={{ textDecoration: 'none', color: 'inherit' }}>
                <span style={{ width: 24, height: 24, color: 'var(--verde)' }}>{Icones.pessoas}</span>
                <div className="corpo"><div className="titulo">Equipe</div><div className="sub">Quem mais lança dados na sua conta</div></div>
              </Link>
            )}
          </div>
        </div>
      ))}

      <SenhaEAparelhos />
      <SeusDados />
      <DadosDeDemonstracao />

      <Aparencia />

      {emStandalone ? (
        <div className="cartao" style={{ marginTop: 18 }}>
          <h2>App instalado</h2>
          <p style={{ marginTop: 6 }}>Você está usando o RuralManager instalado. Ele se atualiza sozinho quando sai versão nova.</p>
        </div>
      ) : (
        <div className="cartao" style={{ marginTop: 18 }}>
          <h2>Instalar o app</h2>
          <p style={{ marginTop: 6, color: 'var(--texto-suave)' }}>
            Fica com ícone na tela inicial, abre em tela cheia e os dados vão direto para a sua conta.
          </p>
          {instalar ? (
            <button type="button" className="btn cheio" style={{ marginTop: 10 }} onClick={() => void instalar.prompt()}>Instalar o app</button>
          ) : ios ? (
            <ol className="passos">
              <li>Abra este site no <strong>Safari</strong>.</li>
              <li>Toque em <strong>Compartilhar</strong> (o quadrado com a seta).</li>
              <li>Escolha <strong>Adicionar à Tela de Início</strong>.</li>
            </ol>
          ) : android ? (
            <ol className="passos">
              <li>Abra este site no <strong>Chrome</strong>.</li>
              <li>Toque no menu <strong>⋮</strong> no canto de cima.</li>
              <li>Escolha <strong>Instalar app</strong> ou <strong>Adicionar à tela inicial</strong>.</li>
            </ol>
          ) : (
            <ol className="passos">
              <li>No <strong>Chrome</strong> ou no <strong>Edge</strong> do computador, clique no ícone de instalar na barra de endereço.</li>
              <li>Ou abra o menu do navegador e escolha <strong>Instalar RuralManager</strong>.</li>
            </ol>
          )}
        </div>
      )}

      <div className="cartao" style={{ marginTop: 18 }}>
        <div className="linha-par"><span>Conectado como</span><span>{sessao?.usuario.nome}</span></div>
        <div className="linha-par"><span>E-mail</span><span>{sessao?.usuario.email}</span></div>
        <BotaoSair className="btn perigo cheio" style={{ marginTop: 12 }} />
      </div>
    </>
  );
}
