import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { CONTATO_EMAIL, REVISAO_DOCUMENTOS } from '../lib/contato';

/** Paginas publicas (abrem sem login): politica de privacidade e termos de uso. */
function PaginaLegal({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <div className="pagina-legal">
      <header className="pagina-legal-topo">
        <Link to="/" className="pagina-legal-marca">RuralManager</Link>
        <nav aria-label="Documentos">
          <Link to="/privacidade">Privacidade</Link>
          <Link to="/termos">Termos de uso</Link>
        </nav>
      </header>
      <main id="conteudo" className="pagina-legal-texto">
        <h1>{titulo}</h1>
        <p className="pagina-legal-data">Última atualização: {REVISAO_DOCUMENTOS}</p>
        {children}
        <p className="pagina-legal-voltar"><Link to="/">Voltar ao RuralManager</Link></p>
      </main>
    </div>
  );
}

function Contato() {
  return <a href={`mailto:${CONTATO_EMAIL}`}>{CONTATO_EMAIL}</a>;
}

export function Privacidade() {
  return (
    <PaginaLegal titulo="Política de privacidade">
      <p>
        O RuralManager é um sistema de gestão agrícola para pequenos e médios produtores. Esta política
        explica quais dados pessoais o sistema trata, para quê e quais são os seus direitos, conforme a
        Lei Geral de Proteção de Dados (Lei nº 13.709/2018, LGPD).
      </p>

      <h2>Quem é a responsável</h2>
      <p>
        A controladora dos dados é Geovana Blasius, responsável pelo RuralManager. Para qualquer assunto
        sobre os seus dados, escreva para <Contato /> ou abra um chamado em <strong>Suporte</strong>, dentro
        do sistema.
      </p>

      <h2>Quais dados tratamos</h2>
      <ul>
        <li><strong>Conta:</strong> nome, CPF, e-mail, telefone (opcional) e a senha, que fica guardada só
          de forma cifrada (não conseguimos ver a sua senha).</li>
        <li><strong>Propriedades:</strong> nome, município, UF, localidade, área e observações de cada
          propriedade da conta, e quem da equipe tem acesso a cada uma.</li>
        <li><strong>Produção:</strong> safras, culturas, colheitas, gastos, saídas, estoque e vendas que você
          lança.</li>
        <li><strong>Seus clientes:</strong> nome, CPF ou CNPJ, telefone e endereço dos compradores que você
          cadastra para emitir as vendas.</li>
        <li><strong>Equipe e suporte:</strong> os usuários que você convida para a sua propriedade e os
          chamados de suporte que você abre.</li>
        <li><strong>Uso:</strong> data do último acesso e registros técnicos do servidor (como horário e
          endereço IP das requisições), usados para segurança e para corrigir erros.</li>
        <li><strong>Histórico de atividades:</strong> o que aconteceu de importante na conta (entradas, tentativas
          de entrar com senha errada, troca de senha, saída de todos os aparelhos, mudanças na equipe, exclusões,
          cópia e correção de dados), com data, hora e quem fez. Não guarda senha, código, e-mail, IP nem o
          conteúdo dos lançamentos. O titular vê o histórico da conta inteira, inclusive o que a equipe fez;
          quem é da equipe vê só o que ele mesmo fez, em <strong>Mais &gt; Atividade da conta</strong>.</li>
      </ul>
      <p>Não pedimos nem guardamos dados de cartão, dados bancários ou localização.</p>

      <h2>Para que usamos</h2>
      <ul>
        <li>Criar e proteger a sua conta, incluindo o envio do código de confirmação de e-mail e do código
          para redefinir a senha.</li>
        <li>Guardar e calcular os seus lançamentos e relatórios (lucro, custo por hectare, produtividade).</li>
        <li>Responder aos seus chamados de suporte.</li>
        <li>Prevenir abuso e acesso indevido, como limitar tentativas de login, e mostrar a você o histórico de
          atividades, para perceber um acesso que não foi seu.</li>
      </ul>
      <p>
        A base legal é a execução do serviço que você pediu ao criar a conta (art. 7º, V, da LGPD) e, nos
        registros de segurança, o legítimo interesse de manter o sistema seguro (art. 7º, IX). Os dados de
        clientes que você cadastra são tratados em seu nome, para a sua gestão comercial.
      </p>
      <p>
        Não vendemos, não alugamos e não usamos os seus dados para publicidade. O sistema não tem anúncios
        nem rastreadores de terceiros.
      </p>

      <h2>Com quem compartilhamos</h2>
      <p>Só com os serviços necessários para o sistema funcionar:</p>
      <ul>
        <li><strong>Render</strong> (hospedagem do site e do servidor, nos Estados Unidos).</li>
        <li><strong>Supabase</strong> (banco de dados, nos Estados Unidos).</li>
        <li><strong>Google (Gmail)</strong>, para enviar os e-mails com os códigos de confirmação e de
          redefinição de senha. O e-mail sai da conta do RuralManager e leva só o seu nome, o seu e-mail e o
          código.</li>
        <li><strong>GitHub</strong>, onde fica a cópia de segurança diária do banco, sempre criptografada. Os
          chamados de suporte comuns também viram tarefas públicas no GitHub do projeto, mas só com o título e
          o texto, depois de tirarmos nome, e-mail, telefone, documentos e links. Chamados sobre segurança ou
          dados pessoais nunca vão para lá.</li>
      </ul>
      <p>
        Como esses serviços ficam fora do Brasil, há transferência internacional de dados, feita com
        provedores que adotam medidas de segurança compatíveis com a LGPD (art. 33). Dados também podem ser
        informados a autoridades quando a lei exigir.
      </p>
      <p>
        Dentro do sistema, cada produtor só vê os próprios dados. Quem você convida para a equipe vê os dados
        da sua propriedade, conforme o perfil que você der.
      </p>

      <h2>Armazenamento no seu aparelho</h2>
      <p>
        O aplicativo guarda no navegador só o necessário para funcionar: a sessão de login (vale 8 horas), o
        tema, a última safra e unidade usadas, o resumo do PIN (se você ligar o PIN, nunca o PIN em si), os
        lançamentos feitos sem internet que ainda não foram enviados e os nomes das listas de escolha (safras,
        culturas, categorias), para lançar sem sinal. Os lançamentos e as listas ficam cifrados, com uma chave
        que nasce e fica no próprio aparelho. Cada lançamento sai do aparelho assim que o servidor confirma, e
        o que ficar 7 dias sem conseguir enviar é apagado. Números, relatórios, clientes e vendas não ficam
        guardados no aparelho: as telas do app ficam salvas para abrir sem internet, os seus dados não. Ao sair
        da conta ou excluir a conta, tudo isso é apagado do aparelho. Não usamos cookies de terceiros.
      </p>

      <h2>Por quanto tempo guardamos</h2>
      <p>
        Os dados ficam guardados enquanto a sua conta existir. Cadastros que nunca confirmaram o e-mail são
        apagados sozinhos depois de 7 dias. Ao excluir a conta, os dados saem do banco na hora, e as cópias
        de segurança antigas deixam de existir em até 14 dias. O histórico de atividades guarda cada registro
        por 1 ano, para segurança, e depois apaga sozinho. Nesse prazo, ninguém consegue alterar nem apagar um
        registro, nem quem administra o sistema. Se a conta for excluída, o que sobra do histórico são só
        números internos, sem nome, e-mail ou CPF, que não ligam mais a ninguém, e eles também somem em até 1 ano.
      </p>

      <h2>Segurança</h2>
      <p>
        Usamos conexão cifrada (HTTPS), senha guardada com BCrypt, sessão com token de validade limitada que
        cai na hora quando você troca a senha ou sai de todos os aparelhos, separação dos dados por produtor,
        histórico de atividades que não pode ser alterado e cópia de segurança diária criptografada. Nenhum sistema é
        totalmente imune a falhas; se houver um incidente que possa trazer risco a você, avisaremos você e a
        ANPD no prazo da lei (Resolução CD/ANPD nº 15/2024), dizendo o que aconteceu, quais dados foram
        afetados e o que você pode fazer.
      </p>

      <h2>Seus direitos</h2>
      <p>
        Você pode, a qualquer momento: confirmar se tratamos os seus dados, acessar, corrigir, pedir uma cópia
        ou a exclusão deles, saber com quem compartilhamos e revogar o consentimento quando ele for a base do
        tratamento (art. 18 da LGPD). Em <strong>Mais &gt; Dados pessoais</strong>, cada pessoa corrige o próprio
        nome e e-mail, e o titular corrige também o CPF, o telefone e o endereço. Em <strong>Mais &gt; Seus
        dados</strong>, o produtor baixa uma cópia de tudo, com o histórico de atividades, e exclui a conta. Para os
        outros pedidos, escreva para <Contato /> ou abra um chamado em Suporte. Respondemos em até 15 dias.
        Você também pode reclamar à Autoridade Nacional de Proteção de Dados (ANPD).
      </p>

      <h2>Crianças</h2>
      <p>O RuralManager é feito para produtores maiores de 18 anos e não deve ser usado por menores.</p>

      <h2>Mudanças nesta política</h2>
      <p>
        Se esta política mudar, a data no topo é atualizada. Mudanças importantes são avisadas dentro do
        sistema.
      </p>
    </PaginaLegal>
  );
}

export function Termos() {
  return (
    <PaginaLegal titulo="Termos de uso">
      <p>
        Estes termos valem para quem usa o RuralManager. Ao criar uma conta ou usar o sistema, você concorda
        com eles e com a <Link to="/privacidade">Política de privacidade</Link>.
      </p>

      <h2>O serviço</h2>
      <p>
        O RuralManager ajuda a organizar safras, culturas, colheitas, gastos, vendas e estoque e a gerar
        relatórios da produção. É oferecido gratuitamente, como está, por Geovana Blasius. O código é aberto,
        sob a licença GNU AGPL-3.0.
      </p>

      <h2>Sua conta</h2>
      <ul>
        <li>Use dados verdadeiros no cadastro, inclusive o seu CPF.</li>
        <li>Guarde a sua senha e não compartilhe o acesso. Para dar acesso a outra pessoa, use
          <strong> Equipe</strong>.</li>
        <li>Você é responsável pelo que é lançado na sua conta.</li>
        <li>Você precisa ter 18 anos ou mais.</li>
      </ul>

      <h2>Seus dados</h2>
      <p>
        Os dados que você lança continuam sendo seus. Usamos esses dados só para fazer o sistema funcionar,
        como explica a Política de privacidade. Ao cadastrar dados de clientes ou de outras pessoas, você deve
        ter o direito de usar esses dados para a sua gestão.
      </p>

      <h2>Uso permitido</h2>
      <p>
        Não use o sistema para atividades ilegais, para tentar acessar dados de outros produtores, para
        sobrecarregar o servidor ou para enviar conteúdo que não seja da sua produção.
      </p>

      <h2>Limites</h2>
      <p>
        Fazemos o possível para manter o sistema no ar e os dados seguros, com cópia de segurança diária, mas
        o serviço é gratuito e pode ficar fora do ar, ficar lento ao acordar ou mudar. Os relatórios são uma
        ajuda para a gestão e não substituem contador, agrônomo ou nota fiscal. Não respondemos por decisões
        tomadas só com base neles, nem por perdas causadas por fatos fora do nosso controle.
      </p>

      <h2>Encerrar a conta</h2>
      <p>
        Você pode excluir a sua conta a qualquer momento em <strong>Mais &gt; Seus dados</strong>, ou pedir
        por <Contato /> ou por um chamado em Suporte. Contas usadas contra estes termos podem ser suspensas.
      </p>

      <h2>Mudanças e contato</h2>
      <p>
        Se estes termos mudarem, a data no topo é atualizada e mudanças importantes são avisadas no sistema.
        Valem as leis do Brasil. Dúvidas: <Contato />.
      </p>
    </PaginaLegal>
  );
}
