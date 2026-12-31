import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api, ApiError } from '../api/client';
import type { PreviaExclusaoPropriedade, Propriedade } from '../api/types';
import { useAuth } from '../auth';
import { lerDecimal, numero } from '../lib/formato';
import { usePropriedade } from '../propriedade';
import { useAvisar } from '../ui/Toast';
import { CampoForm, CampoSenha, Carregando, Folha, Icones, MensagemErro } from '../ui/componentes';

/**
 * Propriedades da conta. Cada uma tem as proprias safras, lavouras, colheitas, gastos, clientes e vendas.
 * Qualquer pessoa escolhe em qual trabalha e qual abre primeiro (padrao); so o titular cadastra, edita e exclui.
 */
export function Propriedades() {
  const { sessao } = useAuth();
  const { propriedades, detalhes, atual, carregando, trocar } = usePropriedade();
  const qc = useQueryClient();
  const avisar = useAvisar();
  const [editando, setEditando] = useState<Propriedade | 'nova' | null>(null);
  const [excluindo, setExcluindo] = useState<Propriedade | null>(null);
  const titularDaConta = sessao?.usuario.perfil === 'PRODUTOR';

  const padrao = useMutation({
    mutationFn: (id: number) => api.put<Propriedade>(`/api/propriedades/${id}/padrao`),
    onSuccess: async (p) => {
      await qc.invalidateQueries({ queryKey: ['propriedades'] });
      avisar(`${p.nome} abre primeiro de agora em diante.`);
    },
  });

  // Sem internet so os nomes estao guardados: a lista aparece, mas sem editar nem excluir.
  const lista: Propriedade[] = detalhes.length > 0 ? detalhes : propriedades.map((p) => ({
    ...p, municipio: null, uf: null, localidade: null, areaHa: null, observacoes: null, papel: 'OPERADOR' as const,
    podeLancar: p.podeLancar !== false, podeEditar: p.podeEditar !== false, podeVerValores: p.podeVerValores !== false,
  }));
  const semDetalhes = detalhes.length === 0;

  return (
    <>
      <div className="cabecalho-pagina">
        <h1>Propriedades</h1>
        {titularDaConta && !semDetalhes && (
          <button className="btn" type="button" onClick={() => setEditando('nova')}>+ Nova</button>
        )}
      </div>
      <p className="aviso">
        Cada propriedade tem as próprias safras, lavouras, colheitas, gastos, clientes e vendas. A que está em uso
        aparece no alto de todas as telas, e a <strong>padrão</strong> é a que abre primeiro neste e nos outros aparelhos.
      </p>
      {carregando && <Carregando />}
      <MensagemErro erro={padrao.error} />
      <div className="lista">
        {lista.map((p) => {
          const titular = p.papel === 'TITULAR' && titularDaConta;
          const local = [p.localidade, p.municipio && p.uf ? `${p.municipio}/${p.uf}` : p.municipio ?? p.uf].filter(Boolean).join(', ');
          return (
            <div key={p.id} className="item propriedade" style={{ cursor: 'default' }}>
              <span className="icone-linha">{Icones.local}</span>
              <div className="corpo">
                <div className="titulo">{p.nome}</div>
                {(local || p.areaHa) && (
                  <div className="sub">{[local, p.areaHa ? `${numero(p.areaHa)} ha` : ''].filter(Boolean).join(' · ')}</div>
                )}
                <div className="etiquetas">
                  {atual?.id === p.id && <span className="etiqueta em-uso">Em uso</span>}
                  {p.padrao && <span className="etiqueta">Padrão</span>}
                  {!semDetalhes && p.papel === 'OPERADOR' && <span className="etiqueta">Você é operador</span>}
                  {!semDetalhes && p.papel === 'OPERADOR' && !p.podeLancar && <span className="etiqueta">Só consulta</span>}
                  {!semDetalhes && p.papel === 'OPERADOR' && p.podeLancar && !p.podeEditar && <span className="etiqueta">Lança, sem corrigir</span>}
                  {!semDetalhes && p.papel === 'OPERADOR' && !p.podeVerValores && <span className="etiqueta">Sem valores</span>}
                </div>
                <div className="acoes-propriedade">
                  {atual?.id !== p.id && (
                    <button type="button" className="btn pequeno"
                      onClick={() => void trocar(p.id).then(() => avisar(`Agora você está em ${p.nome}.`))}>
                      Usar esta
                    </button>
                  )}
                  {!p.padrao && !semDetalhes && (
                    <button type="button" className="btn secundario pequeno" disabled={padrao.isPending} onClick={() => padrao.mutate(p.id)}>
                      Tornar padrão
                    </button>
                  )}
                  {titular && <button type="button" className="btn secundario pequeno" onClick={() => setEditando(p)}>Editar</button>}
                  {titular && lista.length > 1 && (
                    <button type="button" className="btn perigo pequeno" onClick={() => setExcluindo(p)}>Excluir</button>
                  )}
                </div>
              </div>
            </div>
          );
        })}
      </div>
      {titularDaConta && lista.length === 1 && !semDetalhes && (
        <p className="sub" style={{ marginTop: 12 }}>
          A única propriedade não pode ser excluída. Para apagar tudo, use Excluir minha conta em Mais.
        </p>
      )}
      {editando && <FormularioPropriedade propriedade={editando === 'nova' ? null : editando} aoFechar={() => setEditando(null)} />}
      {excluindo && <ExcluirPropriedade propriedade={excluindo} aoFechar={() => setExcluindo(null)} />}
    </>
  );
}

function FormularioPropriedade({ propriedade, aoFechar }: { propriedade: Propriedade | null; aoFechar: () => void }) {
  const qc = useQueryClient();
  const avisar = useAvisar();
  const { trocar } = usePropriedade();
  const inicial = {
    nome: propriedade?.nome ?? '', municipio: propriedade?.municipio ?? '', uf: propriedade?.uf ?? '',
    localidade: propriedade?.localidade ?? '', areaHa: propriedade?.areaHa ? numero(propriedade.areaHa) : '',
    observacoes: propriedade?.observacoes ?? '',
  };
  const [v, setV] = useState(inicial);
  const [usarAgora, setUsarAgora] = useState(true);
  const salvar = useMutation({
    mutationFn: () => {
      const corpo = {
        nome: v.nome.trim(), municipio: v.municipio.trim() || null, uf: v.uf.trim().toUpperCase() || null,
        localidade: v.localidade.trim() || null, areaHa: lerDecimal(v.areaHa), observacoes: v.observacoes.trim() || null,
      };
      return propriedade
        ? api.put<Propriedade>(`/api/propriedades/${propriedade.id}`, corpo)
        : api.post<Propriedade>('/api/propriedades', corpo);
    },
    onSuccess: async (p) => {
      await qc.invalidateQueries({ queryKey: ['propriedades'] });
      if (!propriedade && usarAgora) await trocar(p.id);
      avisar(propriedade ? 'Propriedade atualizada.' : `${p.nome} cadastrada${!propriedade && usarAgora ? '. Agora você está nela.' : '.'}`);
      aoFechar();
    },
  });
  const campos = salvar.error instanceof ApiError ? salvar.error.campos : {};
  const muda = (k: keyof typeof v) => (e: { target: { value: string } }) => setV((x) => ({ ...x, [k]: e.target.value }));
  const enviar = (e: FormEvent) => { e.preventDefault(); salvar.mutate(); };
  const sujo = JSON.stringify(v) !== JSON.stringify(inicial);

  return (
    <Folha titulo={propriedade ? 'Editar propriedade' : 'Nova propriedade'} aoFechar={aoFechar} sujo={sujo}>
      <form onSubmit={enviar}>
        <CampoForm id="prop-nome" rotulo="Nome" erro={campos.nome} dica="Como vocês chamam a propriedade, por exemplo Sítio do Morro.">
          <input id="prop-nome" value={v.nome} onChange={muda('nome')} maxLength={80} required />
        </CampoForm>
        <CampoForm id="prop-localidade" rotulo="Localidade (opcional)" erro={campos.localidade} dica="Comunidade, linha ou estrada.">
          <input id="prop-localidade" value={v.localidade} onChange={muda('localidade')} maxLength={120} />
        </CampoForm>
        <div className="dois-campos">
          <CampoForm id="prop-municipio" rotulo="Município (opcional)" erro={campos.municipio}>
            <input id="prop-municipio" value={v.municipio} onChange={muda('municipio')} maxLength={80} />
          </CampoForm>
          <CampoForm id="prop-uf" rotulo="UF" erro={campos.uf}>
            <input id="prop-uf" value={v.uf} onChange={muda('uf')} maxLength={2} autoCapitalize="characters" placeholder="SC" />
          </CampoForm>
        </div>
        <CampoForm id="prop-area" rotulo="Área total em hectares (opcional)" erro={campos.areaHa}>
          <input id="prop-area" value={v.areaHa} onChange={muda('areaHa')} inputMode="decimal" />
        </CampoForm>
        <CampoForm id="prop-obs" rotulo="Observações (opcional)" erro={campos.observacoes}>
          <textarea id="prop-obs" value={v.observacoes} onChange={muda('observacoes')} maxLength={255} rows={3} />
        </CampoForm>
        {!propriedade && (
          <label className="caixa-marcar">
            <input type="checkbox" checked={usarAgora} onChange={(e) => setUsarAgora(e.target.checked)} />
            Começar a usar esta propriedade agora
          </label>
        )}
        <MensagemErro erro={salvar.error} />
        <button className="btn cheio" type="submit" disabled={salvar.isPending || !v.nome.trim()}>
          {salvar.isPending ? 'Salvando…' : propriedade ? 'Salvar' : 'Cadastrar propriedade'}
        </button>
      </form>
    </Folha>
  );
}

function plural(n: number, um: string, varios: string): string {
  return `${n} ${n === 1 ? um : varios}`;
}

function ExcluirPropriedade({ propriedade, aoFechar }: { propriedade: Propriedade; aoFechar: () => void }) {
  const qc = useQueryClient();
  const avisar = useAvisar();
  const { atual, trocar } = usePropriedade();
  const [senha, setSenha] = useState('');
  const previa = useQuery({
    queryKey: ['propriedades', 'exclusao', propriedade.id],
    queryFn: () => api.get<PreviaExclusaoPropriedade>(`/api/propriedades/${propriedade.id}/exclusao`),
  });
  const excluir = useMutation({
    mutationFn: () => api.post<void>(`/api/propriedades/${propriedade.id}/excluir`, { senha }),
    onSuccess: async () => {
      // Se era a propriedade em uso, o app passa para a padrao que sobrou.
      if (atual?.id === propriedade.id) {
        const restantes = await api.get<Propriedade[]>('/api/propriedades').catch(() => []);
        const proxima = restantes.find((p) => p.padrao) ?? restantes[0];
        if (proxima) await trocar(proxima.id);
      }
      await qc.invalidateQueries({ queryKey: ['propriedades'] });
      avisar(`${propriedade.nome} foi excluída.`);
      aoFechar();
    },
  });
  const p = previa.data;
  const itens = p ? [
    plural(p.safras, 'safra', 'safras'), plural(p.culturas, 'lavoura', 'lavouras'), plural(p.colheitas, 'colheita', 'colheitas'),
    plural(p.gastos, 'gasto', 'gastos'), plural(p.saidas, 'outra saída', 'outras saídas'), plural(p.clientes, 'cliente', 'clientes'),
    plural(p.vendas, 'venda', 'vendas'),
  ] : [];

  return (
    <Folha titulo={`Excluir ${propriedade.nome}`} aoFechar={aoFechar} sujo={senha !== ''}>
      {previa.isLoading && <Carregando />}
      <MensagemErro erro={previa.error} />
      {p && (
        <form onSubmit={(e) => { e.preventDefault(); excluir.mutate(); }}>
          <div className="aviso erro" role="alert">
            Isso apaga para sempre a propriedade <strong>{p.nome}</strong> e tudo o que é dela. Não dá para desfazer.
          </div>
          <p style={{ margin: '12px 0 6px' }}><strong>Vai junto:</strong></p>
          <ul className="lista-exclusao">{itens.map((t) => <li key={t}>{t}</li>)}</ul>
          {p.pessoasComAcesso > 1 && (
            <p className="sub">{plural(p.pessoasComAcesso - 1, 'pessoa da equipe perde', 'pessoas da equipe perdem')} o acesso a ela.</p>
          )}
          <p className="sub">As outras propriedades não mudam. Se quiser guardar uma cópia, use Baixar meus dados em Mais antes.</p>
          <CampoForm id="senha-excluir-propriedade" rotulo="Digite a sua senha para confirmar">
            <CampoSenha id="senha-excluir-propriedade" value={senha} onChange={(e) => setSenha(e.target.value)} autoComplete="current-password" />
          </CampoForm>
          <MensagemErro erro={excluir.error} />
          <button className="btn perigo cheio" type="submit" disabled={excluir.isPending || !senha}>
            {excluir.isPending ? 'Excluindo…' : `Excluir ${p.nome} para sempre`}
          </button>
          <button className="btn secundario cheio" type="button" style={{ marginTop: 8 }} onClick={aoFechar}>Cancelar</button>
        </form>
      )}
    </Folha>
  );
}
