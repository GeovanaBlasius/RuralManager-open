# Histórico de mudanças

Tudo o que muda para quem usa ou para quem mantém o RuralManager fica registrado aqui, do mais novo
para o mais antigo. Quem abre um PR acrescenta uma linha na seção **Ainda não publicado** (veja o
[CONTRIBUTING](CONTRIBUTING.md#10-documentar-tudo-o-que-mudou)).

## Ainda não publicado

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
