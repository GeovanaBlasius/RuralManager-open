import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useAuth } from '../auth';
import { BotaoSair } from '../ui/BotaoSair';
import { LINKS_SECUNDARIOS } from '../ui/Layout';
import { CampoForm, CampoSenha, Icones, MensagemErro } from '../ui/componentes';
import { lerTema, salvarTema, type Tema } from '../lib/tema';
import { quandoFoi, quemFez, type EventoAtividade } from '../lib/atividade';
import { formatarCpfCnpj } from '../lib/formato';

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

interface PerfilConta {
  nome: string; email: string; perfil: string; cpf: string | null; telefone: string | null; endereco: string | null;
  emailPendente: string | null;
}

/**
 * Correcao dos proprios dados (LGPD): nome e e-mail para todos; CPF, telefone e endereco para o titular.
 * E-mail e CPF pedem a senha atual. O e-mail novo so vale depois do codigo mandado para ele.
 */
function DadosPessoais() {
  const { sessao, atualizarUsuario } = useAuth();
  const qc = useQueryClient();
  const titular = sessao?.usuario.perfil === 'PRODUTOR';
  const q = useQuery({ queryKey: ['perfil'], queryFn: () => api.get<PerfilConta>('/api/conta/perfil') });
  const [modo, setModo] = useState<'ver' | 'dados' | 'email' | 'cpf'>('ver');
  const [nome, setNome] = useState('');
  const [telefone, setTelefone] = useState('');
  const [endereco, setEndereco] = useState('');
  const [novoEmail, setNovoEmail] = useState('');
  const [cpf, setCpf] = useState('');
  const [senha, setSenha] = useState('');
  const [codigo, setCodigo] = useState('');
  const [aviso, setAviso] = useState<string | null>(null);

  const aplicar = (p: PerfilConta, texto: string) => {
    qc.setQueryData(['perfil'], p);
    atualizarUsuario({ nome: p.nome, email: p.email, ...(titular ? { produtorNome: p.nome } : {}) });
    setAviso(texto); setModo('ver'); setSenha(''); setCodigo('');
  };
  const salvarDados = useMutation({
    mutationFn: () => api.put<PerfilConta>('/api/conta/perfil', { nome, telefone: telefone || null, endereco: endereco || null }),
    onSuccess: (p) => aplicar(p, 'Dados corrigidos.'),
  });
  const salvarCpf = useMutation({
    mutationFn: () => api.put<PerfilConta>('/api/conta/perfil/cpf', { cpf, senha }),
    onSuccess: (p) => aplicar(p, 'CPF corrigido.'),
  });
  const pedirEmail = useMutation({
    mutationFn: () => api.put<{ pendente: boolean; enviado: boolean; perfil: PerfilConta }>('/api/conta/perfil/email', { email: novoEmail, senha }),
    onSuccess: (r) => aplicar(r.perfil, r.pendente
      ? (r.enviado ? 'Mandamos um código para o e-mail novo. Digite ele abaixo para confirmar.' : 'Não conseguimos mandar o código agora. Tente de novo mais tarde.')
      : 'E-mail trocado.'),
  });
  const confirmarEmail = useMutation({
    mutationFn: () => api.post<PerfilConta>('/api/conta/perfil/email/confirmar', { codigo }),
    onSuccess: (p) => aplicar(p, 'E-mail trocado. Use o novo para entrar.'),
  });
  const cancelarEmail = useMutation({
    mutationFn: async () => { await api.del('/api/conta/perfil/email'); return api.get<PerfilConta>('/api/conta/perfil'); },
    onSuccess: (p) => aplicar(p, 'Troca de e-mail cancelada.'),
  });

  const p = q.data;
  if (!p) return null;
  const abrir = (m: typeof modo) => {
    setAviso(null); setSenha('');
    if (m === 'dados') { setNome(p.nome); setTelefone(p.telefone ?? ''); setEndereco(p.endereco ?? ''); }
    if (m === 'email') setNovoEmail('');
    if (m === 'cpf') setCpf('');
    setModo(m);
  };
  const cancelar = () => { setModo('ver'); setSenha(''); };

  return (
    <div className="cartao" style={{ marginTop: 18 }}>
      <h2>Dados pessoais</h2>
      {aviso && <p className="aviso" role="status" style={{ marginTop: 10 }}>{aviso}</p>}

      {modo === 'ver' && (
        <>
          <dl className="dados-pessoais">
            <dt>Nome</dt><dd>{p.nome}</dd>
            <dt>E-mail</dt><dd>{p.email}</dd>
            {titular && <><dt>CPF</dt><dd>{p.cpf ? formatarCpfCnpj(p.cpf) : '—'}</dd></>}
            {titular && <><dt>Telefone</dt><dd>{p.telefone || '—'}</dd></>}
            {titular && <><dt>Endereço</dt><dd>{p.endereco || '—'}</dd></>}
          </dl>
          {p.emailPendente && (
            <form style={{ marginTop: 12 }} onSubmit={(e) => { e.preventDefault(); confirmarEmail.mutate(); }}>
              <p>Falta confirmar o e-mail novo, <strong>{p.emailPendente}</strong>, com o código que mandamos para ele.</p>
              <CampoForm id="codigo-email" rotulo="Código de 6 dígitos">
                <input id="codigo-email" inputMode="numeric" autoComplete="one-time-code" maxLength={6} value={codigo}
                  onChange={(e) => setCodigo(e.target.value.replace(/\D/g, ''))} />
              </CampoForm>
              <MensagemErro erro={confirmarEmail.error ?? cancelarEmail.error} />
              <button type="submit" className="btn cheio" style={{ marginTop: 10 }} disabled={confirmarEmail.isPending || codigo.length !== 6}>
                {confirmarEmail.isPending ? 'Confirmando…' : 'Confirmar e-mail novo'}
              </button>
              <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} disabled={cancelarEmail.isPending}
                onClick={() => cancelarEmail.mutate()}>Cancelar a troca</button>
            </form>
          )}
          <button type="button" className="btn secundario cheio" style={{ marginTop: 10 }} onClick={() => abrir('dados')}>
            {titular ? 'Corrigir nome, telefone ou endereço' : 'Corrigir nome'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={() => abrir('email')}>Trocar e-mail</button>
          {titular && <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={() => abrir('cpf')}>Corrigir CPF</button>}
        </>
      )}

      {modo === 'dados' && (
        <form style={{ marginTop: 12 }} onSubmit={(e) => { e.preventDefault(); salvarDados.mutate(); }}>
          <CampoForm id="perfil-nome" rotulo="Nome">
            <input id="perfil-nome" value={nome} maxLength={120} autoComplete="name" onChange={(e) => setNome(e.target.value)} required />
          </CampoForm>
          {titular && (
            <>
              <CampoForm id="perfil-telefone" rotulo="Telefone (opcional)">
                <input id="perfil-telefone" value={telefone} maxLength={20} inputMode="tel" autoComplete="tel" onChange={(e) => setTelefone(e.target.value)} />
              </CampoForm>
              <CampoForm id="perfil-endereco" rotulo="Endereço (opcional)">
                <input id="perfil-endereco" value={endereco} maxLength={200} autoComplete="street-address" onChange={(e) => setEndereco(e.target.value)} />
              </CampoForm>
            </>
          )}
          <MensagemErro erro={salvarDados.error} />
          <button type="submit" className="btn cheio" style={{ marginTop: 10 }} disabled={salvarDados.isPending || !nome.trim()}>
            {salvarDados.isPending ? 'Salvando…' : 'Salvar'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={cancelar}>Cancelar</button>
        </form>
      )}

      {modo === 'email' && (
        <form style={{ marginTop: 12 }} onSubmit={(e) => { e.preventDefault(); pedirEmail.mutate(); }}>
          <CampoForm id="perfil-email" rotulo="E-mail novo">
            <input id="perfil-email" type="email" value={novoEmail} maxLength={160} autoComplete="email" onChange={(e) => setNovoEmail(e.target.value)} required />
          </CampoForm>
          <CampoForm id="perfil-email-senha" rotulo="Senha atual">
            <CampoSenha id="perfil-email-senha" value={senha} onChange={(e) => setSenha(e.target.value)} autoComplete="current-password" />
          </CampoForm>
          <p style={{ marginTop: 8, color: 'var(--texto-suave)' }}>O e-mail atual continua valendo até você confirmar o novo com o código.</p>
          <MensagemErro erro={pedirEmail.error} />
          <button type="submit" className="btn cheio" style={{ marginTop: 10 }} disabled={pedirEmail.isPending || !novoEmail || !senha}>
            {pedirEmail.isPending ? 'Enviando…' : 'Trocar e-mail'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={cancelar}>Cancelar</button>
        </form>
      )}

      {modo === 'cpf' && (
        <form style={{ marginTop: 12 }} onSubmit={(e) => { e.preventDefault(); salvarCpf.mutate(); }}>
          <CampoForm id="perfil-cpf" rotulo="CPF correto">
            <input id="perfil-cpf" value={cpf} inputMode="numeric" maxLength={14} onChange={(e) => setCpf(e.target.value)} required />
          </CampoForm>
          <CampoForm id="perfil-cpf-senha" rotulo="Senha atual">
            <CampoSenha id="perfil-cpf-senha" value={senha} onChange={(e) => setSenha(e.target.value)} autoComplete="current-password" />
          </CampoForm>
          <MensagemErro erro={salvarCpf.error} />
          <button type="submit" className="btn cheio" style={{ marginTop: 10 }} disabled={salvarCpf.isPending || !cpf || !senha}>
            {salvarCpf.isPending ? 'Salvando…' : 'Corrigir CPF'}
          </button>
          <button type="button" className="btn secundario cheio" style={{ marginTop: 8 }} onClick={cancelar}>Cancelar</button>
        </form>
      )}
    </div>
  );
}

/** "Atividade da conta": o titular ve a conta inteira, com a equipe; os outros, so o que fizeram. */
function AtividadeDaConta() {
  const { sessao } = useAuth();
  const [tudo, setTudo] = useState(false);
  const q = useQuery({ queryKey: ['atividade'], queryFn: () => api.get<EventoAtividade[]>('/api/conta/atividade') });
  const titular = sessao?.usuario.perfil === 'PRODUTOR';
  const eventos = q.data ?? [];
  const mostrados = tudo ? eventos : eventos.slice(0, 8);
  return (
    <div className="cartao" style={{ marginTop: 18 }}>
      <h2>Atividade da conta</h2>
      <p style={{ marginTop: 6, color: 'var(--texto-suave)' }}>
        {titular ? 'O que aconteceu na conta, inclusive o que a equipe fez.' : 'O que você fez na conta.'}{' '}
        Fica guardado por 1 ano. Se aparecer algo que não foi você, troque a senha e saia de todos os aparelhos.
      </p>
      <MensagemErro erro={q.error} />
      {q.isLoading && <p style={{ marginTop: 10 }}>Carregando…</p>}
      {q.data && eventos.length === 0 && <p style={{ marginTop: 10 }}>Nada registrado ainda.</p>}
      {mostrados.length > 0 && (
        <ul className="lista-atividade">
          {mostrados.map((e, i) => (
            <li key={`${e.quando}-${i}`} className={e.sucesso ? undefined : 'falhou'}>
              <span className="o-que">{e.descricao}</span>
              <span className="quando-quem">{quandoFoi(e.quando)}{quemFez(e) ? ` · ${quemFez(e)}` : ''}</span>
            </li>
          ))}
        </ul>
      )}
      {eventos.length > 8 && (
        <button type="button" className="btn secundario cheio" style={{ marginTop: 10 }} onClick={() => setTudo(!tudo)}>
          {tudo ? 'Mostrar menos' : `Ver as últimas ${eventos.length}`}
        </button>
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
            {grupo === 'Cadastros' && (sessao?.usuario.perfil === 'PRODUTOR' || sessao?.usuario.perfil === 'OPERADOR') && (
              <Link to="/propriedades" className="item" style={{ textDecoration: 'none', color: 'inherit' }}>
                <span style={{ width: 24, height: 24, color: 'var(--verde)' }}>{Icones.local}</span>
                <div className="corpo"><div className="titulo">Propriedades</div><div className="sub">Trocar, cadastrar e escolher a padrão</div></div>
              </Link>
            )}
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
      <DadosPessoais />
      <AtividadeDaConta />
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
