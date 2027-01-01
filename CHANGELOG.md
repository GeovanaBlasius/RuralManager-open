# Histórico de mudanças

Tudo o que muda para quem usa ou para quem mantém o RuralManager fica registrado aqui, do mais novo
para o mais antigo. Quem abre um PR acrescenta uma linha na seção **Ainda não publicado** (veja o
[CONTRIBUTING](CONTRIBUTING.md#10-documentar-tudo-o-que-mudou)).

## Ainda não publicado

### Nova identidade visual (redesign 1 de 5: cores, componentes e temas)
- Cores novas: verde-floresta na marca e no topo do celular, verde natural nos botões e neutros esverdeados no fundo. O tema escuro não usa mais preto puro e o claro não usa mais branco puro.
- Botões, campos, listas, cartões, abas, janelas e avisos sem gradiente, sem brilho e sem efeito de vidro. Cantos menos arredondados, sombras suaves e bordas discretas.
- Campos com contorno visível (3:1) e anel de foco ao digitar. Botão de excluir continua vermelho ao passar o mouse.
- Carregamento mostra uma rodinha discreta, parada para quem pediu menos movimento no aparelho.
- Barra do sistema e ícone instalado usam o verde-floresta nos dois temas.
- Novo teste confere o contraste de todas as cores dos dois temas (WCAG 2.2 AA) e que nenhum componente volta a usar gradiente.
- Só visual: nenhuma regra, tela, API, banco, login, permissão ou modo sem internet mudou. Detalhes em [docs/IDENTIDADE-VISUAL.md](docs/IDENTIDADE-VISUAL.md).

### Várias propriedades por conta (3 de 3: equipe por propriedade)
- **Equipe > Propriedades**: o titular escolhe em quais propriedades cada pessoa da equipe entra e, em cada uma, se ela pode **lançar**, **corrigir e apagar** e **ver valores**. Vale na hora, também nos aparelhos em que a pessoa já está logada, e o acesso tirado fica guardado, desligado.
- O servidor confere as permissões em toda requisição: sem lançar, recusa criar; sem corrigir, recusa mudar e apagar; sem ver valores, recusa a lista de gastos e vendas, o Início e o relatório da safra. Estoque, colheitas e produtividade continuam abertos.
- Na tela, os botões somem e aparece um aviso dizendo o que o titular não liberou. Em Propriedades, o operador vê o que pode fazer em cada uma.
- Operador sem nenhuma propriedade liberada vê um aviso.
- Só operadores da própria conta e só propriedades da própria conta: um operador nunca entra em propriedade de outro titular.
- Histórico de atividades registra quando o titular dá, muda ou tira o acesso de alguém.
- Novos endpoints: `GET /api/usuarios/{id}/acessos` e `PUT /api/usuarios/{id}/acessos/{propriedadeId}`. `GET /api/propriedades` passa a dizer o que a pessoa pode fazer em cada uma.

### Várias propriedades por conta (2 de 3: tela, cadastro e sem internet)
- **Propriedade em uso no alto de todas as telas**, no celular e no notebook. Com mais de uma, troca-se ali mesmo, e listas, Início, relatórios e formulários recarregam para a propriedade escolhida.
- **Mais > Propriedades**: trocar, escolher a padrão (cada pessoa a sua), e para o titular cadastrar, editar e excluir. Excluir mostra antes quantas safras, lavouras, colheitas, gastos, saídas, clientes e vendas vão junto e quem perde o acesso, e pede a senha.
- **Sem internet**: cada lançamento guarda a propriedade em que foi feito e vai para ela, mesmo depois de trocar. O aviso diz em qual propriedade cada um vai entrar. O que o servidor recusar fica guardado com o motivo até a pessoa descartar, também depois dos 7 dias.
- Listas guardadas para lançar sem internet e a última safra e unidade usadas ficam separadas por propriedade.
- Relatório da safra, PDF e planilha mostram a propriedade.
- Se a propriedade escolhida for excluída ou o acesso for tirado, o app volta sozinho para a padrão (a API responde com o código `PROPRIEDADE_SEM_ACESSO`). Excluir a propriedade padrão faz a mais antiga que sobrou virar a padrão.
- Guia de uso com a seção Propriedades.
- Os testes do servidor rodam no horário de Brasília, como o servidor; antes, das 21h à meia-noite, os testes com a data de hoje falhavam.

### Várias propriedades por conta (1 de 3: banco e servidor)
- Cada conta pode ter **várias propriedades**, e cada propriedade tem os próprios registros: safras, lavouras, colheitas, gastos, saídas, clientes e vendas (migração V21, tabelas `propriedade` e `acesso_propriedade`). A tela ainda não muda; o seletor de propriedade vem no próximo PR.
- A migração cria uma "Minha propriedade" para cada conta e põe nela tudo o que já existia, sem apagar nada. Ela confere que todo registro ganhou propriedade e que nenhum ficou na conta errada, e desfaz tudo se algo não bater. As colunas antigas (`produtor_id`) continuam no banco.
- O servidor confere a propriedade em toda requisição pelo cabeçalho `X-Propriedade-Id`. Sem o cabeçalho, vale a única propriedade da pessoa ou a padrão. Propriedade de outra conta, ou sem acesso, responde como se não existisse (404).
- O banco também não deixa um registro apontar para outro de outra propriedade (chaves estrangeiras compostas), e todo registro novo herda a propriedade do registro pai.
- Mesmo período de safra e mesmo comprador podem existir em propriedades diferentes da mesma conta.
- O operador trabalha só nas propriedades em que tem acesso. O operador criado agora ganha acesso à propriedade em uso.
- Novos endpoints em `/api/propriedades`: listar, cadastrar, editar, escolher a padrão, ver o que vai junto numa exclusão e excluir. Cadastrar e excluir são só do titular; excluir pede a senha e não aceita apagar a última propriedade.
- O histórico de atividades guarda em qual propriedade cada evento aconteceu, e o **Baixar meus dados** inclui as propriedades e os acessos.
- Política de privacidade cita os dados das propriedades.

### Segurança e LGPD: histórico de atividades e correção de dados
- A função que protege o histórico roda com `search_path` fixo (V20), atendendo ao aviso do Supabase.
- **Atividade da conta** (Mais): entradas, tentativas com senha errada, bloqueio por muitas tentativas, troca e redefinição de senha, saída de todos os aparelhos, mudanças na equipe, exclusões, cópia e correção de dados. O titular vê a conta inteira, com a equipe; quem é da equipe vê só o que fez. Guarda só tipo, data, quem e qual registro, nunca senha, código, e-mail ou IP (migração V19, tabela `registro_auditoria`).
- O banco não deixa alterar nem esvaziar o histórico, e só deixa apagar um registro depois de 1 ano; uma rotina de madrugada apaga o que passou disso.
- O histórico vai junto no **Baixar meus dados**.
- **Dados pessoais** (Mais): cada pessoa corrige o próprio nome e e-mail; o titular corrige também CPF, telefone e endereço. CPF e e-mail pedem a senha atual. Com a confirmação de e-mail ligada, o e-mail novo só vale depois do código mandado para ele, e o endereço antigo recebe um aviso.
- Procedimento de resposta a incidentes em [`docs/INCIDENTES.md`](docs/INCIDENTES.md), com o prazo da ANPD (Resolução CD/ANPD nº 15/2024).
- Política de privacidade atualizada: histórico, prazo de 1 ano e correção de dados.

### Segurança: sessões, senhas e exclusões
- **Sessões que acabam de verdade**: a API confere no banco, a cada requisição, se a conta está ativa e se aquele login ainda vale (migração V18, coluna `usuario.versao_sessao`). Antes, um operador desativado continuava entrando por até 8 horas.
- **Trocar senha** (Mais > Senha e aparelhos) para titular, operador, admin e suporte, confirmando a senha atual. Os outros aparelhos saem da conta; este continua.
- **Sair de todos os aparelhos**, inclusive deste. Lançamentos feitos sem internet e ainda não enviados ficam guardados para depois do login.
- Redefinir a senha pelo código do e-mail também desconecta todos os aparelhos.
- Excluir safra, cultura, colheita, cliente e venda ficou só com o titular. O operador ainda apaga um gasto ou uma saída avulsa; nas outras telas aparece "Só o titular da conta pode excluir".

### Documentação
- Textos do projeto sem a menção à instituição de ensino e ao curso de origem.

### Início e notebook
- Início com os botões grandes de gasto, colheita e venda sempre. Depois da primeira safra o cartão branco some, e os números e as safras sobem para o lugar dele. Um botão cinza mostra o aviso só quando tocado.
- Notebook: o menu lateral cabe inteiro numa tela de 768 px (Suporte, Equipe e Sair aparecem sem rolar), "Nesta safra" em quatro blocos lado a lado e os botões do cartão branco e de excluir com tamanho de botão.

### Dados no aparelho e sem internet
- Lançamentos feitos sem internet agora ficam **cifrados** no aparelho (antes, em texto aberto) e somem sozinhos após 7 dias sem envio. O app avisa quando faltam poucos dias.
- Reenvio sem duplicar: cada lançamento offline leva uma chave única (`Idempotency-Key`, migração V17).
- O formulário de gasto e de colheita abre sem sinal, com as listas de escolha guardadas cifradas (só nomes e ids).
- O Início abre sem internet com os botões de gasto e colheita.
- Sessão vencida sem internet: o app continua lançando e pede login quando o sinal volta, sem perder a fila.
- **Sair da conta apaga tudo deste aparelho**, e avisa antes se ainda houver lançamento não enviado.
- **PIN do app** opcional (Mais > PIN do app): só um resumo do PIN fica guardado; 5 erros saem da conta.
- Respostas da API nunca vão para o cache do navegador (`cache: no-store` além do `Cache-Control` do servidor).
- Logs sem dado pessoal: e-mail mascarado e, em conflito de dado duplicado, só o nome da regra (antes saía o CPF).
- Issues automáticas do suporte também tiram nomes de clientes e da equipe.
- Endereço da API que não existe responde 404 (antes 500, com a pilha inteira no log).

### Início, cadastros e exclusão
- Início com a ordem do dia a dia: **Gasto** sempre ativo; **Colheita** e **Venda** ficam em cinza até
  existir o que elas precisam e, ao tocar, dizem o que cadastrar antes e levam direto para lá.
- Lançar gasto não cadastra mais safra ou cultura no meio do caminho: se falta a safra, o formulário
  avisa e leva para o cadastro dela. Os campos de cultura e colheita vêm por último e são opcionais.
- Colheita sem cultura cadastrada avisa o que falta. Com uma safra só, ela já vem escolhida.
- Cultura: primeiro escolhe a cultura na lista (Cebola, Milho…), depois escreve a variedade.
- Gasto com o mínimo: categoria e valor bastam; a descrição é opcional (em branco, fica o nome da categoria).
- A última unidade usada na colheita já vem preenchida.
- **Guia de uso** em Mais, com o que pôr em cada campo.
- Corrigido: a página podia ficar sem rolar (por exemplo, no Mais) depois de abrir um cadastro dentro de outro, como o cliente dentro da venda.
- Início do primeiro acesso (sem safra): sem a lista vazia, botões de gasto, colheita e venda maiores e o primeiro passo num cartão branco em destaque.
- Números do Início reorganizados: o resultado em destaque, receita e custo lado a lado, e o total de safras numa faixa.
- Início sem os blocos de produtividade e de ano da colheita: só os números e as safras, uma embaixo da outra. Tocando na safra, aparece tudo o que é dela (culturas, gastos, colheitas e vendas).
- Excluir uma safra, cultura ou colheita leva junto tudo o que depende dela, numa transação só, sem pedir para apagar cada coisa antes. Antes de confirmar, o app mostra o que vai junto. Uma venda com itens de outra safra continua, sem o item apagado. Os clientes ficam.
- Mesmo visual do Início nas outras telas: ícone em quadradinho verde em cada linha das listas, valores maiores, e lista vazia com o cartão branco e o botão verde.
- Gasto sem descrição não repete a categoria na lista; colheita mostra o estoque primeiro.
- Venda não cadastra colheita no meio: escolhe uma que já existe (a venda vem depois da colheita).
- Menos texto nos formulários e nas listas vazias, e botões com uma palavra.

### React 19
- React e React DOM 18 → 19 (com os tipos), TanStack Query 5.59 → 5.109. Uma linha de código mudou (`useRef` com valor inicial, como o React 19 pede).

### Ferramentas do front atualizadas
- Vite 5 → 8, @vitejs/plugin-react 4 → 6, Vitest 2 → 5, vite-plugin-pwa 0.20 → 2, TypeScript 5.6 → 7. Precisa de Node 22.12 ou mais novo.
- `npm audit` das ferramentas caiu de 11 alertas (3 críticos) para 4 moderados, todos dentro do gerador do PWA usado só no build. O que vai para o navegador do usuário tem 0 alertas.

### Spring Boot 4
- Spring Boot 3.5 → 4.2.1 (Spring Framework 7, Hibernate 7, Jackson 3), springdoc 2.10 → 3.3.1.
- Flyway pelo `spring-boot-starter-flyway`, JSON com Jackson 3 (`tools.jackson`), testes com `@MockitoBean` e `TestRestTemplate` do `spring-boot-resttestclient`.
- Para quem usa, nada muda; as respostas de erro trazem os campos em ordem alfabética.

### Java 25 e imagens do Docker
- Java 21 → 25 (a versão LTS atual), no código, no Docker (`maven:3.9-eclipse-temurin-25` e `eclipse-temurin:25-jre`) e no CI.
- Front: `node:22-alpine` → `node:26-alpine` (LTS atual) no build e `nginx:1.27-alpine` → `nginx:1.31-alpine` no site.

### Atualizações pequenas e manutenção

- Dependabot abre só as atualizações pequenas, agrupadas num PR por tipo; as grandes são feitas à mão, uma por vez e testadas.
- GitHub Actions nas versões novas (checkout, setup-node, setup-java, upload-artifact e CodeQL v4).
- Spring Boot 3.3.5 → 3.5.16 e springdoc 2.6 → 2.10.3 (correções de segurança; a 3.3 já não recebia mais).

## 2026-12-28 (tarde)

- Acentuação dos catálogos (V15) e das mensagens.
- Safra com nome livre, de um ano só (2026) ou de dois (2026/2027), e ano oficial pela data da
  colheita: painel "Por ano da colheita" (V16).
- Licença trocada de MIT para **GNU AGPL-3.0**: quem modificar e distribuir, ou publicar como site,
  precisa manter o código aberto.
- Guia de contribuição completo, modelos de issue e de PR, código de conduta, CODEOWNERS,
  Dependabot e CodeQL.

## 2026-12-28

- E-mails de código de cadastro e de nova senha pela API do Gmail, sem precisar de domínio próprio.
  O Resend continua como alternativa.
- Páginas públicas de **Política de privacidade** e **Termos de uso**, abertas sem login.
- LGPD: em **Mais > Seus dados**, o produtor baixa uma cópia de tudo e exclui a conta. Cadastros que
  nunca confirmaram o e-mail são apagados sozinhos depois de 7 dias. Aceite dos termos no cadastro.
- Banco: a V13 fecha o acesso público às tabelas pela API do provedor do banco.
- Perfil **Suporte**, que só atende chamados. Chamados comuns viram issues no GitHub sem dados
  pessoais (V14). Chamados sobre segurança ou dados pessoais ficam privados.

## 2026-12-27

- E-mail pelo Brevo (substituído pelo Gmail em 2026-12-28).
- Backup automático do banco só liga quando a variável `BACKUP_ATIVO` está ativa.
- Primeira versão aberta: safras, culturas, colheitas, gastos, saídas, clientes, vendas e
  relatórios; app instalável no celular (PWA); lançamentos guardados sem internet.
