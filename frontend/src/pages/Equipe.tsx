import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api, ApiError } from '../api/client';
import type { AcessoDaEquipe, UsuarioConta } from '../api/types';
import { useAuth } from '../auth';
import { CampoForm, CampoSenha, Carregando, Folha, MensagemErro } from '../ui/componentes';
import { useAvisar } from '../ui/Toast';

export function Equipe() {
  const { sessao } = useAuth();
  const qc = useQueryClient();
  const [novo, setNovo] = useState(false);
  const [acessosDe, setAcessosDe] = useState<UsuarioConta | null>(null);
  const q = useQuery({ queryKey: ['equipe'], queryFn: () => api.get<UsuarioConta[]>('/api/usuarios'), enabled: sessao?.usuario.perfil === 'PRODUTOR' });
  const alternar = useMutation({
    mutationFn: (u: UsuarioConta) => api.put(`/api/usuarios/${u.id}/${u.ativo ? 'desativar' : 'ativar'}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['equipe'] }),
  });

  if (sessao?.usuario.perfil !== 'PRODUTOR') {
    return <p className="aviso">Só o produtor titular gerencia a equipe.</p>;
  }

  return (
    <>
      <div className="cabecalho-pagina">
        <h1>Equipe</h1>
        <button className="btn" type="button" onClick={() => setNovo(true)}>+ Convidar</button>
      </div>
      <p className="aviso">Cônjuge, filho ou contador podem lançar dados na sua conta como <strong>operadores</strong>. Eles não gerenciam a equipe. Em <strong>Propriedades</strong> você escolhe em quais propriedades cada pessoa entra e o que ela pode fazer em cada uma.</p>
      {q.isLoading && <Carregando />}
      <MensagemErro erro={q.error ?? alternar.error} />
      <div className="lista">
        {q.data?.map((u) => (
          <div key={u.id} className="item" style={{ cursor: 'default' }}>
            <div className="corpo">
              <div className="titulo">{u.nome}</div>
              <div className="sub">{u.email} · {u.perfil === 'PRODUTOR' ? 'Titular' : 'Operador'}{u.ativo ? '' : ' · desativado'}</div>
            </div>
            {u.perfil !== 'PRODUTOR' && (
              <div className="acoes-equipe">
                {u.ativo && (
                  <button type="button" className="btn pequeno" onClick={() => setAcessosDe(u)}>Propriedades</button>
                )}
                <button type="button" className="btn secundario pequeno" disabled={alternar.isPending} onClick={() => alternar.mutate(u)}>
                  {u.ativo ? 'Desativar' : 'Reativar'}
                </button>
              </div>
            )}
          </div>
        ))}
      </div>
      {novo && <NovoOperador aoFechar={() => setNovo(false)} />}
      {acessosDe && <AcessosDaPessoa pessoa={acessosDe} aoFechar={() => setAcessosDe(null)} />}
    </>
  );
}

function NovoOperador({ aoFechar }: { aoFechar: () => void }) {
  const qc = useQueryClient();
  const [v, setV] = useState({ nome: '', email: '', senha: '' });
  const criar = useMutation({
    mutationFn: () => api.post('/api/usuarios/operadores', v),
    onSuccess: async () => { await qc.invalidateQueries({ queryKey: ['equipe'] }); aoFechar(); },
  });
  const campos = criar.error instanceof ApiError ? criar.error.campos : {};
  const muda = (k: keyof typeof v) => (e: { target: { value: string } }) => setV((x) => ({ ...x, [k]: e.target.value }));
  const enviar = (e: FormEvent) => { e.preventDefault(); criar.mutate(); };
  const sujo = v.nome !== '' || v.email !== '' || v.senha !== '';

  return (
    <Folha titulo="Convidar operador" aoFechar={aoFechar} sujo={sujo}>
      <form onSubmit={enviar}>
        <CampoForm id="n" rotulo="Nome" erro={campos.nome}><input id="n" value={v.nome} onChange={muda('nome')} required /></CampoForm>
        <CampoForm id="e" rotulo="E-mail" erro={campos.email}><input id="e" type="email" value={v.email} onChange={muda('email')} required /></CampoForm>
        <CampoForm id="s" rotulo="Senha inicial" erro={campos.senha} dica="Mínimo de 8 caracteres. Combine a senha com a pessoa pessoalmente.">
          <CampoSenha id="s" value={v.senha} onChange={muda('senha')} autoComplete="new-password" />
        </CampoForm>
        <MensagemErro erro={criar.error} />
        <button className="btn cheio" type="submit" disabled={criar.isPending}>{criar.isPending ? 'Criando…' : 'Criar acesso'}</button>
      </form>
    </Folha>
  );
}

const PERMISSOES: { campo: 'podeLancar' | 'podeEditar' | 'podeVerValores'; rotulo: string; dica: string }[] = [
  { campo: 'podeLancar', rotulo: 'Lançar', dica: 'Cadastrar safra, cultura, gasto, colheita, saída, cliente e venda.' },
  { campo: 'podeEditar', rotulo: 'Corrigir e apagar', dica: 'Mudar um lançamento e apagar um gasto ou uma saída avulsa.' },
  { campo: 'podeVerValores', rotulo: 'Ver valores', dica: 'Resultado, receita, custo, gastos e vendas em reais.' },
];

/**
 * Em quais propriedades a pessoa entra e o que pode fazer em cada uma. Cada mudanca vale na hora: o servidor
 * confere o acesso a cada requisicao.
 */
function AcessosDaPessoa({ pessoa, aoFechar }: { pessoa: UsuarioConta; aoFechar: () => void }) {
  const qc = useQueryClient();
  const avisar = useAvisar();
  const chave = ['equipe', 'acessos', pessoa.id];
  const q = useQuery({ queryKey: chave, queryFn: () => api.get<AcessoDaEquipe[]>(`/api/usuarios/${pessoa.id}/acessos`) });
  const salvar = useMutation({
    mutationFn: (a: AcessoDaEquipe) => api.put<AcessoDaEquipe>(`/api/usuarios/${pessoa.id}/acessos/${a.propriedadeId}`, {
      ativo: a.ativo, podeLancar: a.podeLancar, podeEditar: a.podeEditar, podeVerValores: a.podeVerValores,
    }),
    onSuccess: (salvo, pedido) => {
      qc.setQueryData<AcessoDaEquipe[]>(chave, (lista) => lista?.map((x) => (x.propriedadeId === salvo.propriedadeId ? salvo : x)));
      avisar(pedido.ativo ? `Acesso de ${pessoa.nome} a ${salvo.nome} salvo.` : `${pessoa.nome} não entra mais em ${salvo.nome}.`);
    },
  });
  const mudar = (a: AcessoDaEquipe, mudancas: Partial<AcessoDaEquipe>) => salvar.mutate({ ...a, ...mudancas });

  return (
    <Folha titulo={`Propriedades de ${pessoa.nome}`} aoFechar={aoFechar}>
      <p className="sub" style={{ marginBottom: 12 }}>Cada mudança vale na hora, também nos aparelhos em que a pessoa já está logada.</p>
      {q.isLoading && <Carregando />}
      <MensagemErro erro={q.error ?? salvar.error} />
      <div className="lista">
        {q.data?.map((a) => (
          <div key={a.propriedadeId} className="cartao acesso-propriedade">
            <label className="caixa-marcar">
              <input type="checkbox" checked={a.ativo} disabled={salvar.isPending}
                onChange={(e) => mudar(a, { ativo: e.target.checked })} />
              {a.nome}
            </label>
            {a.ativo && (
              <div className="permissoes" role="group" aria-label={`O que ${pessoa.nome} pode fazer em ${a.nome}`}>
                {PERMISSOES.map((p) => (
                  <label key={p.campo} className="caixa-marcar pequena">
                    <input type="checkbox" checked={a[p.campo]} disabled={salvar.isPending}
                      onChange={(e) => mudar(a, { [p.campo]: e.target.checked })} />
                    <span><strong>{p.rotulo}</strong><span className="dica">{p.dica}</span></span>
                  </label>
                ))}
              </div>
            )}
          </div>
        ))}
      </div>
      <button type="button" className="btn secundario cheio" style={{ marginTop: 14 }} onClick={aoFechar}>Pronto</button>
    </Folha>
  );
}
