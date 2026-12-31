import { Link, useLocation } from 'react-router-dom';
import { usePropriedade } from '../propriedade';
import { useAvisar } from './Toast';
import { Icones } from './componentes';

/**
 * Faixa no alto de todas as telas, no celular e no notebook, que mostra em qual propriedade a pessoa esta.
 * Com mais de uma, e ali mesmo que se troca. Tudo o que aparece e tudo o que se lanca e da propriedade em uso.
 */
export function SeletorPropriedade() {
  const { propriedades, atual, trocar } = usePropriedade();
  const avisar = useAvisar();
  const { pathname } = useLocation();
  if (!atual) return null;
  const varias = propriedades.length > 1;

  return (
    <div className="faixa-propriedade" role="region" aria-label="Propriedade em uso">
      <span className="icone" aria-hidden="true">{Icones.local}</span>
      {varias ? (
        <>
          <label htmlFor="propriedade-em-uso" className="rotulo">Propriedade</label>
          <select id="propriedade-em-uso" value={atual.id}
            onChange={(e) => {
              const id = Number(e.target.value);
              const nome = propriedades.find((p) => p.id === id)?.nome;
              void trocar(id).then(() => { if (nome) avisar(`Agora você está em ${nome}.`); });
            }}>
            {propriedades.map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}
          </select>
        </>
      ) : (
        <>
          <span className="rotulo">Propriedade</span>
          <strong className="nome">{atual.nome}</strong>
        </>
      )}
      {pathname !== '/propriedades' && <Link to="/propriedades" className="gerenciar">{varias ? 'Gerenciar' : 'Ver'}</Link>}
    </div>
  );
}
