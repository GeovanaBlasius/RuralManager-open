# Dados no aparelho, modo sem internet e onde dado pessoal pode parar

Este documento lista cada lugar onde um dado de quem usa o RuralManager pode ficar guardado ou escapar,
e o que o sistema faz em cada um. Vale para quem mantém o projeto e para quem revisa um PR (LGPD).

## O que fica no aparelho

| O quê | Onde | Por quanto tempo | Protegido como |
|---|---|---|---|
| Sessão de login (token, nome, e-mail, perfil) | `localStorage` `rm.sessao` | 8 horas (sem internet, até 7 dias, só para continuar lançando) | Token curto; a API recusa token vencido e o que foi encerrado (troca de senha, sair de todos, conta desativada) |
| Lançamentos feitos sem internet, cada um com a propriedade em que foi feito | `localStorage` `rm:fila-cifrada` | Até o servidor confirmar, no máximo 7 dias; o que o servidor recusou fica até a pessoa descartar | Cifrado (AES-GCM 256) |
| Nomes das listas de escolha (safras, culturas, categorias, unidades, destinos), separados por propriedade, e os nomes das propriedades | `localStorage` `rm:listas-cifradas` | Até sair da conta; trocadas a cada abertura com internet | Cifrado; só nome e id, nada de valores, clientes ou estoque |
| Chave da cifra | IndexedDB `rm-cofre` | Até sair da conta | Chave **não exportável**: nem o próprio app lê os bytes dela |
| Última safra e unidade usadas, por propriedade | `localStorage` `rm:ultima:*` | Até sair da conta | Só o número de cada uma |
| Propriedade em uso | `localStorage` `rm:propriedade:*` | Até sair da conta | Só o número da propriedade; o servidor confere o acesso em toda chamada |
| PIN do app (opcional) | `localStorage` `rm:pin` | Até desligar ou sair | Só um resumo PBKDF2-SHA-256 com sal, nunca o PIN |
| Tema, aviso de privacidade lido | `localStorage` | Sempre | Não identifica ninguém |
| Telas do app (HTML, JS, CSS, ícones) | Cache do service worker | Até a próxima versão | Não contém dados |

**Nunca ficam no aparelho:** respostas da API (o service worker não guarda nada de `/api`, o servidor manda
`Cache-Control: no-store` e o app pede `cache: 'no-store'`), números, relatórios, clientes, vendas, estoque.

**Sair da conta** (e excluir a conta, e errar o PIN 5 vezes) apaga tudo o que está acima, menos tema e
aviso lido, e apaga a chave da cifra. Se ainda houver lançamento não enviado, o app avisa antes de sair.
**Sessão vencida** (o servidor recusou o token) só apaga a sessão: a fila cifrada fica para ser enviada
depois do novo login, pela mesma conta.

**Risco que sobra:** alguém com o celular desbloqueado e o app aberto vê o que o app mostra. Para isso existe
o PIN do app (Mais > PIN do app), que tranca a tela ao abrir e depois de 5 minutos fora.

## Modo sem internet

- Funciona **no navegador e instalado**, desde que o site tenha sido aberto uma vez com internet (o service
  worker guarda as telas e as listas são buscadas ao abrir).
- **Instalado é mais garantido.** No iPhone, o Safari apaga os dados de sites **não instalados** depois de
  alguns dias sem uso (inclusive a fila). Instalar: Safari > Compartilhar > Adicionar à Tela de Início.
  No Android: Chrome > menu ⋮ > Instalar app.
- O que dá para lançar sem sinal: gasto e colheita (e saída, se a lista de colheitas já estava aberta).
  Cadastros que outros dependem (safra, cultura, venda) precisam de internet.
- Reenvio sem duplicar: cada lançamento leva uma chave gerada no aparelho no cabeçalho `Idempotency-Key`;
  se a resposta se perder e o app enviar de novo, o servidor devolve o registro já salvo (colunas
  `chave_envio`, migração V17, índice único). Teste: `ReenvioOfflineIT`.
- **Várias propriedades:** cada lançamento guarda a propriedade em que foi feito e vai para ela (cabeçalho
  `X-Propriedade-Id`), mesmo que a pessoa troque de propriedade antes de a internet voltar. Se o servidor
  recusar (acesso tirado, propriedade excluída, chave já usada em outra propriedade), o lançamento fica
  guardado com o motivo até a pessoa descartar. Lançamentos de antes das várias propriedades vão para a
  padrão. Testes: `filaOffline.test.ts`, `VariasPropriedadesIT`.

## Outros lugares onde dado pessoal poderia escapar

| Lugar | Situação |
|---|---|
| Logs do Spring | Sem corpo de requisição. E-mail aparece mascarado (`m***@dominio`, `Mascara.email`). Conflito de dado duplicado registra só o nome da regra, nunca a mensagem do banco (que repetia o CPF). |
| Logs do Nginx | Endereço e caminho da página; nenhum dado vai em query string. |
| Mensagens de erro da API | Textos fixos; o detalhe técnico fica no log, sem dados. Endereço que não existe dá 404 sem pilha no log (antes dava 500 e enchia o log). |
| Endereços (URL) | Nenhum CPF, e-mail ou código vai na URL; o código de verificação e o de recuperação vão no corpo. `Referrer-Policy: no-referrer`. |
| Preenchimento automático | Senhas com `current-password`/`new-password`; código com `one-time-code`; PIN e busca com `autocomplete=off`. |
| Exportações (CSV, PDF, "Seus dados") | Geradas no próprio aparelho e salvas onde a pessoa escolher. O app não guarda cópia. |
| Issues automáticas do suporte | Texto anonimizado: e-mail, CPF/CNPJ, telefone, CEP, links e os nomes do produtor, da equipe e dos clientes saem antes de ir para o GitHub. Chamados de segurança nunca viram issue. |
| Backups do banco | Cifrados (AES-256) e guardados por 14 dias; depois de excluir a conta, somem das cópias em até 14 dias (está na política de privacidade). |
| Excluir a conta | Apaga no banco na hora e apaga tudo deste aparelho. |
