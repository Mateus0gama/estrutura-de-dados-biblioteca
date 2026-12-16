# Explicação do projeto: Sistema de Gestão de Biblioteca Universitária

Este documento explica como o sistema foi construído: a arquitetura, o funcionamento das três
estruturas de dados, a complexidade das operações, as decisões de projeto e os limites conhecidos.
Ele foi escrito para servir de base à apresentação de 30 minutos e à conversa com o professor.

---

## 1. Visão geral

O sistema é uma aplicação de console em Java, com dados fictícios mantidos em memória. Ele cobre o
ciclo de vida dos exemplares e das solicitações dos usuários: cadastros, empréstimos, renovações,
devoluções, reservas com fila, multas simuladas, relatórios e desfazer.

### 1.1 Arquitetura em camadas

O código é separado em quatro camadas. Cada uma depende apenas das que estão abaixo dela:

| Pacote                        | Responsabilidade                                                               | Exemplos                                                             |
| ----------------------------- | ------------------------------------------------------------------------------ | -------------------------------------------------------------------- |
| `biblioteca.modelo`           | Entidades e estados. Não contém regras de fluxo.                               | `Titulo`, `Exemplar`, `Usuario`, `Emprestimo`, `Reserva`, `Operacao` |
| `biblioteca.estruturas`       | As três estruturas de dados, implementadas pelo grupo. Não conhecem o domínio. | `ListaDuplamenteEncadeada`, `Fila`, `Pilha`                          |
| `biblioteca.servico`          | Regras de negócio. É a única camada que altera o estado do acervo.             | `Biblioteca`, `Relatorios`, `Relogio`, `RegraNegocioException`       |
| `biblioteca.interfaceconsole` | Leitura e exibição. Não contém regras.                                         | `MenuConsole`, `Entrada`                                             |

Os dados de demonstração ficam em `biblioteca.dados`, e o ponto de entrada é `biblioteca.Main`.

A separação permite trocar o console por outra interface, como uma API web, sem reescrever as regras.
Isso é o que o enunciado chama de "separação entre entidades, estruturas, regras de negócio e interação".

### 1.2 Para quem vem de TypeScript/JavaScript

Se você já programa em TypeScript, muitas ideias se traduzem diretamente:

| Java                                          | TypeScript / JavaScript                                  | Observação                                                                                                                               |
| --------------------------------------------- | -------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| `class Titulo { private final String isbn; }` | `class Titulo { private readonly isbn: string; }`        | Em Java, `private` é aplicado pelo compilador. Em TS, o `private` some na saída compilada; `#isbn` é o equivalente em tempo de execução. |
| `record Dados(String titulo, int ano) {}`     | `type Dados = Readonly<{ titulo: string; ano: number }>` | Um `record` é imutável e ganha `equals`, `hashCode` e `toString` automaticamente.                                                        |
| `Optional<Titulo>`                            | `Titulo \| undefined`                                    | `Optional` obriga a tratar a ausência explicitamente, como o `?.` e o `??`.                                                              |
| `Iterable<T>` / `Iterator<T>`                 | `[Symbol.iterator]()` / `for...of`                       | Basta implementar `iterator()` para usar `for (x : lista)`.                                                                              |
| `enum Situacao { DISPONIVEL, ... }`           | `enum Situacao { DISPONIVEL, ... }`                      | Igual na ideia. O `switch` com seta do Java funciona como um `switch` exaustivo.                                                         |
| `BigDecimal`                                  | não há equivalente direto                                | `number` do JS usa ponto flutuante binário e erra em somas como `0.1 + 0.2`. Por isso o dinheiro usa `BigDecimal`.                       |
| `LocalDate`                                   | `Temporal.PlainDate` (API ainda em proposta no JS)       | Data sem hora e imutável. Evita o problema de fuso horário do `Date` do JS.                                                              |
| `array.push()` / `array.pop()`                | `Pilha` (próprio)                                        | `pop` e `push` do array em JS são O(1) no fim.                                                                                           |
| `array.shift()`                               | `Fila` (próprio)                                         | `shift()` em JS é O(n), porque desloca os elementos. Nossa fila é O(1).                                                                  |

---

## 2. As três estruturas de dados

Todas foram implementadas pelo grupo, sem usar `java.util.LinkedList` ou `java.util.Queue`, como exige
o enunciado. Cada uma tem uma responsabilidade clara nas regras de negócio.

### 2.1 Lista duplamente encadeada (`ListaDuplamenteEncadeada<T>`)

**O que é.** Uma sequência de nós. Cada nó guarda o valor e duas referências: `anterior` e `proximo`.
Com as duas referências é possível percorrer nos dois sentidos.

```text
cabeca                                            cauda
  |                                                 |
[ null | A | prox ] <-> [ ant | B | prox ] <-> [ ant | C | null ]
```

**Onde é usada.** Em quatro lugares, todos com percurso ou busca:

- `catalogo` (títulos): pesquisa, navegação do primeiro ao último e vice-versa, filtros;
- `usuarios`: busca por matrícula;
- `movimentacoes` (empréstimos e devoluções): histórico, atrasos e relatórios;
- `reservas` (registro de todas as reservas): consulta de reservas do usuário e expiração.

**Remoção lógica.** Em vez de desligar o nó da lista, a remoção marca `removido = true`. Os percursos
e buscas pulam esses nós. Essa escolha tem duas razões: o histórico continua íntegro (o enunciado
proíbe apagar registros históricos) e nenhuma referência externa fica apontando para um nó perdido.

**Operações e complexidade.**

| Operação                  | Complexidade                                                      | Motivo                                     |
| ------------------------- | ----------------------------------------------------------------- | ------------------------------------------ |
| `inserirNoFim`            | O(1)                                                              | A cauda é mantida diretamente.             |
| `buscar(predicado)`       | O(n)                                                              | Percorre do início até encontrar.          |
| `removerLogicamente`      | O(n)                                                              | Precisa localizar o nó antes de marcá-lo.  |
| `primeiro()` / `ultimo()` | O(1) normalmente; O(k) se os k nós das pontas estiverem removidos | Pula removidos nas extremidades.           |
| `tamanho()`               | O(1)                                                              | Contador `ativos` mantido a cada operação. |
| percurso completo         | O(n)                                                              | Visita cada nó uma vez.                    |

### 2.2 Fila (`Fila<T>`)

**O que é.** Uma fila FIFO (primeiro a chegar, primeiro a sair), com referências para a frente e para o
fim. Enfileirar e desenfileirar são O(1), porque nenhum elemento precisa ser deslocado.

**Onde é usada.** Dentro de cada `Titulo`, como `filaReservas`. A fila é do título, e não do exemplar,
porque a regra diz que a reserva é feita para o título.

**Operações e complexidade.**

| Operação                 | Complexidade | Motivo                                                                             |
| ------------------------ | ------------ | ---------------------------------------------------------------------------------- |
| `enfileirar`             | O(1)         | Liga um nó novo à cauda.                                                           |
| `desenfileirar`          | O(1)         | Remove a frente.                                                                   |
| `espiar`                 | O(1)         | Lê a frente.                                                                       |
| `remover(predicado)`     | O(n)         | Localiza o nó e religa o anterior a ele. Usada no cancelamento de reserva da fila. |
| `posicaoDe(predicado)`   | O(n)         | Conta a posição até encontrar. Usada em RF17.                                      |
| `inserirNaPosicao(p, v)` | O(n)         | Caminha até a posição p. Usada para desfazer um cancelamento.                      |

**Por que `remover` no meio preserva a ordem.** A função apenas religa `anterior.proximo` ao nó seguinte
ao removido. Os demais nós não mudam de posição relativa, então a ordem de chegada se mantém. Esse é o
requisito de RF16 e do cenário 5 dos testes.

### 2.3 Pilha (`Pilha<T>`)

**O que é.** Uma pilha LIFO (o último a entrar é o primeiro a sair), implementada com um topo e nós que
apontam para o nó abaixo.

**Onde é usada em duas instâncias:**

- `historico`: todas as operações de circulação e administração, para RF21;
- `pilhaDesfazer`: somente operações reversíveis, para RF22.

**Por que duas pilhas.** Se houvesse uma só, um empréstimo (não reversível) no topo bloquearia o
desfazer de uma edição feita antes dele. Com duas pilhas, o desfazer sempre enxerga a operação
reversível mais recente, e o histórico continua completo.

**Operações e complexidade.**

| Operação                              | Complexidade              |
| ------------------------------------- | ------------------------- |
| `empilhar` / `desempilhar` / `espiar` | O(1)                      |
| iteração (histórico)                  | O(n), do topo para a base |

---

## 3. Modelagem: estados e transições

As regras que mais importam ficam em máquinas de estado. Elas são a parte mais fácil de explicar na
apresentação.

### 3.1 Situação do exemplar

```text
                 emprestar                          devolver (sem fila)
   DISPONIVEL ───────────────▶ EMPRESTADO ─────────────────────────────▶ DISPONIVEL
       │  ▲                        │
       │  │                        │ devolver (com reserva elegível)
       │  │ restaurar /            ▼
       │  │ undo              RESERVADO ◀──── reserva liberada (devolução, restauração, expiração ou cancelamento)
       │  │                        │
       │  │                        │ retirar reserva
       │  │                        ▼
       │  │                    EMPRESTADO
       │
       │ perdido / danificado / em manutenção
       ▼
  PERDIDO | DANIFICADO | EM_MANUTENCAO
       │
       │ baixa (também a partir de DISPONIVEL)
       ▼
    BAIXADO  (final)
```

### 3.2 Ciclo de vida da reserva

```text
AGUARDANDO ──(exemplar liberado e reserva elegível)──▶ DISPONIVEL_PARA_RETIRADA ──(retirada)──▶ ATENDIDA
    │                                                        │
    ├──(cancelamento)──▶ CANCELADA                           ├──(prazo de 2 dias vencido)──▶ EXPIRADA
    │                                                        │
    └──(usuário ficou inelegível ao ser chamado)──▶ CANCELADA └──(cancelamento)──▶ CANCELADA
```

### 3.3 Invariantes

O sistema mantém algumas invariantes, verificadas pela fachada `Biblioteca`:

1. **Um exemplar DISPONIVEL nunca tem reservas aguardando no seu título.** Toda liberação de exemplar
   passa por `disponibilizarExemplar`, que atende a fila antes de marcar o exemplar como disponível.
   Assim, nenhum exemplar fica livre enquanto há alguém esperando.
2. **Unicidade.** ISBN, matrícula e código patrimonial são únicos entre os registros não removidos.
3. **Histórico preservado.** Empréstimos e reservas encerrados nunca são apagados.

---

## 4. Regras de negócio e onde estão no código

| Regra do enunciado                                             | Implementação                                                          |
| -------------------------------------------------------------- | ---------------------------------------------------------------------- |
| Usuário inativo ou bloqueado não empresta nem retira reserva   | `validarElegibilidadeEmprestimo` e `retirarReserva`                    |
| Limite de empréstimos simultâneos                              | `validarElegibilidadeEmprestimo`, com o limite de 3 definido em `Main` |
| Exemplar em manutenção, perdido ou danificado não é emprestado | `emprestar`, que exige situação DISPONIVEL                             |
| Renovação negada com reserva pendente                          | `renovar` e `existeReservaPendente`                                    |
| Devolução atualiza o exemplar e verifica a fila                | `devolver`, que chama `disponibilizarExemplar`                         |
| Reserva é para o título, e a fila preserva a ordem de chegada  | `Titulo.filaReservas` e `proximaReservaElegivel`                       |
| Registros históricos não podem ser apagados                    | Remoção lógica em `ListaDuplamenteEncadeada`; baixa mantém o registro  |
| Multa simulada por dia de atraso                               | `devolver`, com `valorMultaDiaria` em `BigDecimal`                     |

---

## 5. Decisões de projeto

Esta seção registra as escolhas que mais exigem justificativa na apresentação. Para cada uma, o que
foi decidido, por que, e qual é o custo.

### 5.1 Estruturas próprias, e não as da biblioteca padrão

**Decisão.** A lista, a fila e a pilha são implementadas pelo grupo.

**Por quê.** O enunciado exige isso expressamente. Além disso, implementar permite explicar cada
ponteiro e cada complexidade.

**Onde a biblioteca padrão foi usada.** `ArrayList` guarda os exemplares dentro de cada título, e
`HashMap` e `EnumMap` aparecem em contadores de relatórios. A decisão foi usar a biblioteca padrão
onde a estrutura não é o foco da disciplina. Os exemplares de um título são poucos, e a lista deles
não precisa de encadeamento.

### 5.2 Remoção lógica

**Decisão.** Nenhum elemento é removido fisicamente da lista de títulos, de movimentações ou de reservas.

**Por quê.** Preserva o histórico (exigência do enunciado), evita referências penduradas e torna a
operação simples. O custo é que a lista cresce com o tempo. Em um sistema real, isso seria resolvido
com arquivamento periódico.

### 5.3 A fila de reservas pertence ao título

**Decisão.** Cada `Titulo` tem sua própria `Fila<Reserva>`.

**Por quê.** A regra diz que a reserva é para o título, não para um exemplar. Uma fila por título
reflete isso diretamente. Uma fila por exemplar exigiria mover reservas quando um exemplar fosse
emprestado ou baixado.

### 5.4 Usuário inelegível é removido da fila, e não apenas pulado

**Decisão.** Quando um exemplar é liberado e o primeiro da fila está inativo ou bloqueado, essa reserva
é cancelada e removida. O sistema então olha o próximo.

**Alternativas consideradas.** Deixar o usuário na fila e apenas pulá-lo na liberação. Essa opção
mantém uma expectativa que o sistema não cumpre: o usuário continuaria "esperando" para sempre.

**Custo.** O usuário precisa fazer a reserva de novo quando voltar a ficar apto.

### 5.5 Bloqueio é derivado, e não um campo

**Decisão.** `motivoBloqueio` calcula o bloqueio a partir de dois fatos: multa pendente ou empréstimo
com data prevista vencida.

**Por quê.** Um campo `bloqueado` ficaria desatualizado assim que a data passasse. Calcular na hora
garante consistência com o relógio atual.

### 5.6 Relógio injetado

**Decisão.** A classe `Relogio` é passada para a fachada. Ela não usa `LocalDate.now()` diretamente.

**Por quê.** Permite simular a passagem de dias (atrasos, multas e expiração de reservas) sem esperar
e torna os testes determinísticos. O menu Administração tem a opção "Avançar dias simulados".

### 5.7 Desfazer com duas pilhas e apenas operações reversíveis

**Decisão.** A pilha de desfazer guarda somente as operações que trazem uma reversão. Empréstimos e
devoluções não são reversíveis.

**Por quê.** Desfazer um empréstimo exigiria reverter multas, prazos e a fila de reservas que
dependeram dele. Isso ficaria complexo e arriscado. Limitar o desfazer às operações administrativas
mantém a consistência, e é o que o enunciado pede: "pelo menos três operações reversíveis".

**Operações reversíveis implementadas:**

| Operação                                           | O que o desfazer faz                                   | Quando é recusado                                 |
| -------------------------------------------------- | ------------------------------------------------------ | ------------------------------------------------- |
| Cadastro de título                                 | Remove logicamente o título                            | Se o título já tiver exemplares                   |
| Edição de dados bibliográficos                     | Restaura a versão anterior dos dados                   | Nunca (o ISBN não muda)                           |
| Cadastro de exemplar                               | Remove o exemplar do título                            | Se o exemplar já circulou, ou se já foi reservado |
| Registro como perdido, danificado ou em manutenção | Volta o exemplar ao acervo, atendendo a fila se houver | Se a situação já tiver mudado                     |
| Cancelamento de reserva ainda na fila              | Devolve a reserva à posição original                   | Se a reserva não estiver mais cancelada           |

**Consequência importante.** O desfazer segue a ordem LIFO. Se uma operação posterior, não reversível,
tiver mexido no mesmo exemplar, o desfazer da anterior é recusado com uma explicação. Isso impede
que o acervo fique inconsistente.

### 5.8 Dinheiro em `BigDecimal`

**Decisão.** Multas e saldos usam `BigDecimal` com duas casas decimais.

**Por quê.** `double` representa frações binárias e acumula erros de arredondamento. Com `BigDecimal`,
3 dias de R$ 1,50 dão exatamente R$ 4,50. A comparação é feita com `compareTo`, e não com `equals`,
porque `2.0` e `2.00` são diferentes para o `equals`.

### 5.9 Exceção de regra de negócio como `RuntimeException`

**Decisão.** Erros previsíveis (ISBN duplicado, exemplar indisponível, usuário bloqueado) lançam
`RegraNegocioException`, uma exceção não verificada.

**Por quê.** O tratamento acontece em um único lugar, o laço do menu, que mostra a mensagem e
continua. Exceções verificadas obrigariam cada método intermediário a declarar a exceção sem agregar
nada.

### 5.10 Unicidade por busca linear

**Decisão.** Para verificar se um ISBN, matrícula ou patrimônio já existe, o sistema percorre a lista.

**Custo.** O(n) por verificação. Para o volume de uma biblioteca de demonstração, isso é irrelevante.

**Alternativa.** Um `HashMap` de índice daria O(1), mas duplicaria o estado e exigiria manter o índice
sincronizado em cada remoção. Fica registrado como melhoria futura.

### 5.11 Validação em duas camadas

**Decisão.** A interface valida o formato (número dentro do intervalo, data no padrão dd/mm/aaaa, opção
válida da lista). A fachada valida as regras (unicidade, existência, transições de estado).

**Por quê.** Separa "o texto está bem formado" de "a operação é permitida". Cada camada faz uma coisa.

---

## 6. Complexidade das operações principais

Variáveis: `T` = títulos, `E` = exemplares por título (média), `U` = usuários, `M` = movimentações
(empréstimos registrados), `R` = reservas registradas.

| Operação do serviço                           | Complexidade             | Observação                                                                                              |
| --------------------------------------------- | ------------------------ | ------------------------------------------------------------------------------------------------------- |
| `cadastrarTitulo`                             | O(T)                     | Verifica unicidade do ISBN e insere no fim.                                                             |
| `cadastrarExemplar`                           | O(T·E)                   | Verifica unicidade do patrimônio em todo o acervo.                                                      |
| `pesquisar`                                   | O(T·p)                   | `p` é o número de palavras-chave de cada título.                                                        |
| `disponibilidade`                             | O(E)                     | Conta os exemplares do título.                                                                          |
| `emprestar`                                   | O(R·T·E + M + U)         | Expira reservas vencidas antes (pior caso R·T·E); depois verifica bloqueio e limite, que percorrem `M`. |
| `devolver`                                    | O(R·T·E + M + T)         | Mesma expiração inicial; localiza o empréstimo em `M` e atende a fila em O(1) por reserva elegível.     |
| `reservar`                                    | O(R + U + T·E)           | Verifica disponibilidade e reserva ativa do usuário.                                                    |
| `cancelarReserva`                             | O(R + T)                 | Busca a reserva; a remoção na fila é O(n) da fila.                                                      |
| `renovar`                                     | O(M + R)                 | Verifica bloqueio e reserva pendente.                                                                   |
| `desfazerUltimaOperacao`                      | O(1) + custo da reversão | A reversão de cancelamento é O(n) da fila.                                                              |
| `relatórios` (títulos e usuários mais ativos) | O(M·T + t log t)         | Para cada movimentação, a descrição é buscada no catálogo; `t` é o número de itens ranqueados.          |

A expiração de reservas aparece em quase todas as operações. Ela é O(R) no laço, mais a localização
do exemplar. Em um sistema maior, o caminho natural seria indexar as reservas por prazo.

---

## 7. Testes e cenários de validação

O arquivo `test/biblioteca/testes/CenariosValidacao.java` contém 15 cenários, executados sem framework
externo. Cada um cria seu próprio acervo com relógio fixo.

| #   | Cenário                                                                              | Requisito                  |
| --- | ------------------------------------------------------------------------------------ | -------------------------- |
| 1   | ISBN e matrícula duplicados são recusados                                            | Seção 7 do enunciado       |
| 2   | Empréstimo de exemplar indisponível ou em manutenção é recusado                      | Seção 7                    |
| 3   | Devolução atrasada calcula a multa (2 dias × R$ 1,50 = R$ 3,00) e bloqueia o usuário | Seção 7; RF11              |
| 4   | Reserva sem disponíveis; devolução atende a fila na ordem de chegada                 | Seção 7; RF13, RF14        |
| 5   | Cancelamento de reserva intermediária preserva a ordem                               | Seção 7; RF16              |
| 6   | Renovação negada com reserva pendente; permitida sem reserva                         | Seção 7; RF12              |
| 7   | Desfazer operação administrativa restaura os dados                                   | Seção 7; RF22              |
| 8   | Limite de três empréstimos simultâneos                                               | RF09                       |
| 9   | Usuário inativo não empresta nem reserva                                             | RF09                       |
| 10  | Reserva liberada e não retirada expira e libera o exemplar                           | RF15                       |
| 11  | Desfazer cancelamento devolve a posição original                                     | RF22                       |
| 12  | Cadastro de exemplar já emprestado não é desfeito                                    | Limite documentado de RF22 |
| 13  | Lista: percurso nos dois sentidos e remoção lógica                                   | Estrutura 1                |
| 14  | Fila: FIFO, remoção no meio e inserção em posição                                    | Estrutura 2                |
| 15  | Pilha: LIFO                                                                          | Estrutura 3                |

Todos os cenários passam. Para executar, veja o README.

---

## 8. Limitações conhecidas

Declarar as limitações é parte da avaliação ("tratamento de exceções" e "justificar decisões").

1. **Dados apenas em memória.** Ao encerrar, tudo se perde. Persistência em arquivo é uma das
   extensões opcionais do enunciado e não foi implementada.
2. **Empréstimos e devoluções não são reversíveis.** Pelo motivo explicado na seção 5.7.
3. **O limite de empréstimos é checado na retirada, e não no momento em que a reserva é liberada.**
   Se o usuário chegar ao limite nesse intervalo, o exemplar fica reservado para ele até o prazo vencer.
4. **Reservas de títulos sem exemplar ficam aguardando.** Isso é o comportamento esperado: quando
   um exemplar for cadastrado, ele é destinado à primeira reserva elegível.
5. **Baixa de exemplar não redistribui a fila.** Se o título ficar sem exemplares ativos, as reservas
   continuam aguardando até um novo cadastro. Não há notificação.
6. **Sem notificações.** Quando uma reserva é liberada, o sistema registra a operação no histórico,
   mas não avisa o usuário.
7. **Quitação de multa é simulada.** Não há controle de pagamento, apenas zeragem do saldo.
8. **Bloqueio por atraso não é liberado automaticamente.** O usuário só fica apto quando devolve o
   exemplar atrasado e quita a multa.
9. **Unicidade por busca linear.** Adequada ao volume da demonstração (ver seção 5.10).
10. **Acentos no console.** Em terminais que não usam UTF-8, os acentos aparecem como caracteres
    estranhos. O README traz a instrução para configurar o terminal.

---

## 9. Roteiro sugerido para a apresentação (30 minutos)

Esta sequência cobre os itens da seção 10 do enunciado. Os tempos são aproximados.

| Tempo       | Conteúdo                    | Sugestão                                                                                                                  |
| ----------- | --------------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| 0:00–3:00   | Problema e objetivo         | Mostre uma situação real: alguém espera um livro que já foi reservado por outra pessoa.                                   |
| 3:00–6:00   | Requisitos e escopo         | Mostre o menu principal e explique os 28 RFs em grupos (catálogo, circulação, reservas, relatórios).                      |
| 6:00–10:00  | Modelagem e arquitetura     | Use a seção 1.1 deste documento e o diagrama de pacotes.                                                                  |
| 10:00–16:00 | As três estruturas          | Desenhe a lista com as duas referências, a fila de um título e a pilha de desfazer. Mostre o código de `remover` na fila. |
| 16:00–19:00 | Regras e máquinas de estado | Mostre a máquina de estados do exemplar (seção 3.1).                                                                      |
| 19:00–25:00 | Demonstração                | Siga o roteiro do README: empréstimo, recusa, devolução atrasada com multa, fila, cancelamento e desfazer.                |
| 25:00–28:00 | Testes e complexidade       | Rode `CenariosValidacao` e mostre a tabela da seção 6.                                                                    |
| 28:00–30:00 | Limitações e perguntas      | Cite as três mais importantes da seção 8.                                                                                 |

**Dica.** A apresentação vale 25 pontos, e todos os integrantes precisam dominar o código. Divida as
partes de forma que cada pessoa explique uma estrutura ou uma regra e responda perguntas sobre ela.
