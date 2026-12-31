# Regras de negócio: da especificação ao código

Mapa das regras da especificação original (RN01 a RN14, numeradas na
própria especificação) e das demais regras de validação descritas na mesma seção, numeradas
aqui a partir de RN15 para ficarem rastreáveis. Para cada uma: onde o banco garante
(migração/constraint), onde o serviço Java garante, e qual teste cobre.

Legenda de teste: **✅** coberto hoje: `❌` sem teste ainda (ver item de testes de
integração — Testcontainers).

## Regras de relacionamento (RN01–RN14, numeração da especificação)

| RN | Resumo | Garantido no banco | Garantido no serviço | Teste |
|---|---|---|---|---|
| RN01 | Produtor 1:N Propriedade 1:N Safra | `fk_safra_produtor` (V4), `fk_propriedade_produtor` e `fk_safra_propriedade` (V21) | `SafraServico` filtra tudo por `contexto.propriedadeId()` | ✅ `IsolamentoEntreProdutoresIT`, `VariasPropriedadesIT` |
| RN02 | Safra 1:N Cultura | `fk_cultura_safra` (V4) | `CulturaServico.buscar/criar` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN03 | Safra 1:N Gasto | `fk_gasto_safra` (V5) | `GastoServico.criar` exige `safraId` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN04 | Produto N:M Safra via Cultura | `fk_cultura_produto` + `fk_cultura_safra` (V4) | `CulturaServico.criar` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN05 | Cultura 1:N Gasto (opcional) | `fk_gasto_cultura` (V5), `cultura_id` nulo permitido | `GastoServico.vinculos` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN06 | Cultura 1:N Colheita (opcional) | `fk_colheita_cultura` (V4) | `ColheitaServico.criar` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN07 | UnidadeMedida 1:N Colheita | `fk_colheita_unidade` (V4) | `ColheitaServico.unidade` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN08 | Categoria 1:N Gasto | `fk_gasto_categoria` (V5) | `GastoServico.categoria` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN09 | Colheita 1:N ItemFatura | `fk_item_colheita` (V6) | `FaturaServico.gravarItens` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN10 | Colheita 1:N Saída; vendido + destinado ≤ colhido | sem CHECK agregando linhas (Postgres puro não expressa `SUM` entre tabelas sem gatilho); `ColheitaRepository.bloquear` (`PESSIMISTIC_WRITE`) evita corrida | `FaturaServico.conferir` e `SaidaServico` somam vendido+destinado antes de aceitar | ✅ `EstoqueEConcorrenciaIT` (inclui duas vendas concorrentes: só uma passa) |
| RN11 | Colheita 1:N Gasto | `fk_gasto_colheita` (V5) + `fk_gasto_cultura_colheita` composta (V11) | `GastoServico.vinculos` | ❌ |
| RN12 | Destino 1:N Saída | `fk_saida_destino` (V5); destino em uso não pode ser removido: sem `ON DELETE CASCADE`, `CatalogoNomeadoServico.excluir` dá `flush()` e a API devolve 409 | `DestinoServico extends CatalogoNomeadoServico` | ❌ |
| RN13 | Cliente 1:N Fatura | `fk_fatura_cliente` (V6) | `FaturaServico.criar` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |
| RN14 | Fatura 1:N ItemFatura | `fk_item_fatura` + `uk_item_fatura_unico` (V6) | `FaturaServico.gravarItens` | ✅ indireto: `IsolamentoEntreProdutoresIT` (monta o cenário pela API) |

Além das 14 relações, a especificação pede duas chaves estrangeiras **compostas** que o MySQL
original tinha e que a V11 reproduziu no Postgres: `gasto(safra_id, cultura_id) →
cultura(safra_id, id)` e `gasto(cultura_id, colheita_id) → colheita(cultura_id, id)`, as
duas com `MATCH SIMPLE` (permite `cultura_id`/`colheita_id` nulos). Antes eram garantidas
só pelo serviço (`GastoServico.vinculos`); agora o banco também garante.

## Várias propriedades por conta (V21)

Cada conta (produtor) tem uma ou mais propriedades, e cada registro pertence a uma só:
`safra`, `cliente`, `cultura`, `colheita`, `gasto`, `saida`, `fatura` e `item_fatura` têm
`propriedade_id NOT NULL`.

- **No banco**: chaves estrangeiras compostas `(propriedade_id, pai_id) → pai(propriedade_id, id)`
  impedem que um registro aponte para outro de outra propriedade (por exemplo, a venda de uma
  propriedade com a colheita de outra). A função `herdar_propriedade()` preenche a propriedade de
  um registro novo a partir do pai. Período da safra (`uk_safra_periodo`) e documento do cliente
  (`uk_cliente_documento`) são únicos por propriedade.
- **No servidor**: `PropriedadeAtual` lê o cabeçalho `X-Propriedade-Id` e confere em
  `acesso_propriedade` se a pessoa tem acesso ativo àquela propriedade. Sem o cabeçalho vale a única
  propriedade da pessoa ou a `usuario.propriedade_padrao_id`; com várias e nenhuma padrão, a API
  pede para escolher (422). Sem acesso, ou propriedade de outra conta, responde 404.
- **Quem pode o quê**: cadastrar e excluir propriedade só o titular. Excluir pede a senha, mostra
  antes o que vai junto (`GET /api/propriedades/{id}/exclusao`) e não aceita apagar a última
  propriedade. O operador vê só as propriedades em que tem acesso.
- **Lançamento sem internet**: a mesma `Idempotency-Key` reenviada na mesma propriedade devolve o
  registro já salvo; em outra propriedade a API recusa (409) e nunca devolve o registro da outra.
- **Migração**: a V21 cria "Minha propriedade" para cada produtor, liga o titular e os operadores a
  ela e põe nela todos os registros, conferindo no fim que nenhum ficou sem propriedade ou na conta
  errada. As colunas `produtor_id` antigas ficam no banco.

- **Equipe por propriedade**: o titular decide, em cada propriedade, se cada operador entra e se pode
  lançar (`pode_lancar`), corrigir e apagar (`pode_editar`) e ver valores (`pode_ver_valores`), em
  `acesso_propriedade`. `ContextoUsuario.exigirLancar/exigirEditar/exigirVerValores` conferem em cada
  serviço; o titular pode tudo nas próprias propriedades. Sem ver valores ficam fechados a lista e o detalhe
  de gastos e vendas, o painel e o relatório da safra. Só operadores e propriedades da própria conta.

Testes: `OperadoresPorPropriedadeIT` (permissões por propriedade, acesso tirado na hora com a padrão
trocada, histórico, e titular ou operador de outra conta recusados), `VariasPropriedadesIT` (isolamento entre propriedades da mesma conta e de contas
diferentes, padrão, operador, exclusão, reenvio sem internet e chaves compostas) e
`MigracaoVariasPropriedadesIT` (sobe um banco até a V20 com dados fictícios de dois produtores,
roda a V21 e confere contagens, donos e acessos).

## Demais regras de validação (descritas na especificação, não numeradas lá)

| RN | Resumo | Garantido no banco | Garantido no serviço | Teste |
|---|---|---|---|---|
| RN15 | Produtor: CPF único e validado quanto ao formato | `uk_produtor_cpf`, `ck_produtor_cpf` (V1) | `Documentos.cpfValido`, `AuthService.cadastrar` | ✅ `DocumentosTest` |
| RN16 | Safra: ano início obrigatório ≥ 1900; ano fim obrigatório, igual ao início (safra de um ano só, rótulo `2026`) ou o seguinte (safra que atravessa o ano, rótulo `2026/2027`). As duas formas convivem para o mesmo produtor. O nome ("Cebola 26/27") é livre e opcional (V16) e, quando preenchido, aparece no lugar dos anos | `ck_safra_ano_inicio`, `ck_safra_ano_fim` e `uk_safra_periodo` (V4); `safra.nome` (V16) | `SafraServico.validarPeriodo`, `Safra.rotulo` | ✅ `SafraTest`, `SafraFormatosIT` |
| RN17 | Cultura: área plantada > 0 | `ck_cultura_area` (V4) | `CulturaServico.validarCampos` | ❌ |
| RN18 | Cultura: plantio obrigatório, não futuro, dentro do período da safra | sem CHECK (depende da safra relacionada) | `Datas.naoFutura`, `CulturaServico.validarCampos` | ✅ `RegrasDeDataIT` (fora do período e plantio futuro) |
| RN19 | Cultura: não repete produto + variedade na mesma safra | `uk_cultura_natural` (V4) | `CulturaServico.criar/atualizar` (mensagem amigável antes do banco reclamar) | ❌ |
| RN20 | UnidadeMedida: fator de conversão para quilos é opcional | coluna `fator_kg` nula permitida (V3) | — | ❌ |
| RN21 | Categoria: nome único; em uso não pode ser removida | `UNIQUE(nome)`; sem cascade + `flush()` → 409 | `CatalogoNomeadoServico` | ❌ |
| RN22 | Gasto: valor > 0; data não futura; descrição opcional (em branco, fica o nome da categoria) | `ck_gasto_valor` (V5) | `GastoServico.validarData`, `GastoServico.descricaoOuCategoria` | ❌ |
| RN23 | Colheita: quantidade > 0; data não futura e não anterior ao plantio | `ck_colheita_qtd` (V4) | `ColheitaServico.validarData` | ✅ `RegrasDeDataIT` (colheita antes do plantio) |
| RN24 | Destino: nome único; em uso não pode ser removido | `UNIQUE(nome)`; sem cascade + `flush()` → 409 | `CatalogoNomeadoServico` | ❌ |
| RN25 | Saída: quantidade > 0; data não futura e não anterior à colheita | `ck_saida_qtd` (V5) | `SaidaServico` | ✅ `RegrasDeDataIT` (saída antes da colheita) |
| RN26 | Cliente: CPF/CNPJ único e validado quanto ao formato | `uk_cliente_documento`, `ck_cliente_documento` (V6) | `Documentos.cpfOuCnpjValido`, `ClienteServico.documento` | ✅ `DocumentosTest` |
| RN27 | Fatura: data da compra não futura | sem CHECK (regra de serviço) | `FaturaServico.criar` | ❌ |
| RN28 | Item da fatura: quantidade e preço unitário > 0 | `ck_item_quantidade`, `ck_item_preco` (V6) | — | ❌ |
| RN29 (do sistema, não da especificação) | Cadastro novo só entra após confirmar o código de 6 dígitos enviado ao e-mail; cadastro pendente não segura CPF nem e-mail | colunas `email_verificado`, `codigo_verificacao_*` (V12) | `AuthService.cadastrar/verificarEmail/reenviarCodigo` | ✅ `AutenticacaoIT` |

### Diferença proposital da RN26 em relação à especificação

A especificação original pede CPF/CNPJ do cliente **único no sistema inteiro** (ele não previa
múltiplos produtores usando o mesmo banco). Na aplicação real, cada produtor é uma conta
isolada (multi-tenant), e dois produtores diferentes podem muito bem vender para o mesmo
comprador sem que um veja o cadastro do outro. Por isso a unicidade virou **por produtor**
(`UNIQUE(produtor_id, cpf_cnpj)`, não `UNIQUE(cpf_cnpj)`) e, desde a V21, **por propriedade**
(`UNIQUE(propriedade_id, cpf_cnpj)`). Essa mudança é intencional e
seguida das demais diferenças de schema, listadas no README.

## Cobertura de testes

Suíte atual: 17 testes unitários (`Documentos`, `Datas`, `Safra`, `RelatorioCalculos`) e 37 de
integração (inclui `BuscaIT`: busca por nome nas listas de clientes e colheitas, paginação e isolamento) com Testcontainers/Postgres real (`*IT`): isolamento entre produtores
(`IsolamentoEntreProdutoresIT`), estoque e venda concorrente (`EstoqueEConcorrenciaIT`),
regras de data (`RegrasDeDataIT`), login, recuperação de senha e limitador de tentativas
(`AutenticacaoIT`), perfis ADMIN/PRODUTOR/OPERADOR (`PerfisIT`) e o contrato do relatório com os
números da modelagem original (`RelatorioContratoIT`: soja 18,5 ha, 620 sc60, 2.010,81 kg/ha). `mvn test`
roda tudo (precisa do Docker ligado).

Ainda sem teste dedicado: RN11 (chaves compostas da V11, hoje só exercitadas indiretamente),
RN12/RN21/RN24 (catálogo em uso não é removido: 409), RN17, RN19, RN20, RN22, RN27 e RN28.

### Ano oficial da colheita

O nome e os anos da safra servem para o produtor se organizar. Para os números, valem as datas reais:
a data de plantio de cada cultura e a data de cada colheita. O **ano oficial** de uma colheita é o ano
da data em que ela foi colhida. Uma safra "2026/2027" colhida em dezembro de 2026 conta em 2026, e a
parte colhida em janeiro de 2027 conta em 2027. O painel calcula colheitas e receita por ano da
colheita (`RelatorioServico.painel`, campo `porAnoDaColheita`; o Início usa só para saber se já há colheita), o relatório da safra e o CSV mostram os
anos das colheitas (`anosDaColheita`), e o estoque traz o ano de cada colheita (`anoDaColheita`).
Coberto por `SafraFormatosIT`.

## Exclusão em cascata

Excluir uma **safra** apaga, numa transação só, as culturas, colheitas, gastos (gerais e ligados), outras saídas e os itens de venda das colheitas dela. Excluir uma **cultura** apaga as colheitas, os gastos ligados a ela ou às colheitas, as saídas e os itens de venda. Excluir uma **colheita** apaga os gastos ligados, as saídas e os itens de venda. A venda que fica sem item é apagada; a que ainda tem item de outra colheita continua. Clientes nunca são apagados. Antes de confirmar, o app mostra a contagem (`GET /api/{safras|culturas|colheitas}/{id}/exclusao`). Código: `ExclusaoEmCascata`; teste: `ExclusaoEmCascataIT`.

**Quem exclui:** só o titular da conta (perfil PRODUTOR) exclui safra, cultura, colheita, cliente e venda. O operador lança e corrige, vê a prévia do que iria junto, e pode apagar só um gasto ou uma saída avulsa, para corrigir um lançamento. A API recusa com 403 (`ContextoUsuario.exigirTitular`) e o app esconde o botão. Teste: `ExclusaoSoDoTitularIT`.

