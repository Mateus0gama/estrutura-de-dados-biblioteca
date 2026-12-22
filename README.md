# Sistema de Gestão de Biblioteca Universitária

Projeto do **Grupo 2** da disciplina **Algoritmos e Estruturas de Dados I** (Bacharelado em Sistemas de Informação — IFS Sergipe).

Aplicação de console em Java com dados fictícios mantidos em memória que modela o ciclo de vida dos exemplares e das solicitações dos usuários. As três estruturas exigidas — **lista duplamente encadeada**, **fila** e **pilha** — foram implementadas do zero pelo grupo e aplicadas nas regras reais do sistema.

- **Explicação completa das estruturas, decisões de projeto e complexidade:** [Explicação do projeto](explicação%20do%20projeto.md)
- **Documentação do código (JavaDoc):** [docs/javadoc/index.html](docs/javadoc/index.html)

---

## Requisitos de ambiente

- **JDK 17 ou superior** (testado com JDK 21). O código utiliza `record`, `switch` com seta (`->`) e `Optional`, disponíveis a partir do Java 17.
- Nenhuma biblioteca externa é necessária.

Para verificar a versão instalada:

```bash
javac -version
```

---

## Compilação

Execute os comandos a partir da pasta raiz do projeto (onde ficam `src/`, `test/` e `README.md`).

**Linux e macOS:**

```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src test -name "*.java")
```

**Windows (PowerShell)**

```powershell
javac --release 17 -encoding UTF-8 -d out (Get-ChildItem src,test -Recurse -Filter *.java).FullName
```

**Windows (Prompt de Comando)**

```cmd
mkdir out
dir /s /b src\*.java test\*.java > fontes.txt
javac -encoding UTF-8 -d out @fontes.txt
```

> A compilação deve terminar sem erros nem avisos.

---

## Execução

**Linux e macOS:**

```bash
java -Dstdout.encoding=UTF-8 -cp out biblioteca.Main
```

**Windows:** antes de executar, ative a codificação UTF-8 no terminal para que os acentos apareçam corretamente:

```cmd
chcp 65001
java -Dstdout.encoding=UTF-8 -cp out biblioteca.Main
```

Ao iniciar, o sistema carrega automaticamente os dados de demonstração e exibe o menu principal. Digite o número da opção desejada e pressione `ENTER`. A opção `0` volta ao menu anterior ou encerra o programa.

---

## Testes de validação

Após compilar, execute os testes de relatórios com `java -ea -cp out biblioteca.testes.TestesRelatorios`. A classe usa os cadastros de demonstração e realiza empréstimos, devoluções, quitações e retiradas de reservas com o relógio controlado.

Para executar todas as suítes no PowerShell, use o comando abaixo.

```powershell
Get-ChildItem test/biblioteca/testes/Testes*.java | ForEach-Object {
    java -ea -cp out "biblioteca.testes.$($_.BaseName)"
    if ($LASTEXITCODE -ne 0) { throw "Falha em $($_.BaseName)" }
}
```

## Relatórios, indicadores e filtros (RF23 a RF27)

A opção **7** abre o `MenuRelatorios`. Os rankings leem a lista duplamente encadeada de movimentações do `ServicoEmprestimo`. Cada retirada conta uma vez, inclusive após a devolução. Renovar apenas altera o prazo. Informe as datas em `dd/mm/aaaa` e um limite positivo. As duas datas entram na contagem. Empates seguem a ordem alfabética da descrição.

| Opção | Consulta | Tempo médio |
|---|---|---|
| 7 → 1 (RF23) | Agrupa os empréstimos por ISBN, reunindo exemplares do mesmo título. | O(M + T + K log K) |
| 7 → 2 (RF24) | Lista empréstimos ativos com prazo vencido no relógio do sistema e usuários com saldo pendente. A devolução em atraso lança a multa e a quitação retira o usuário da lista de devedores. | O(M + U) |
| 7 → 3 (RF25) | Agrupa retiradas por matrícula e mostra nome, matrícula e quantidade. | O(M + K log K) |
| 7 → 4 (RF26) | Conta títulos e exemplares por situação. O total do acervo exclui baixados e o total de registros os inclui. | O(T + E) |
| 7 → 5 e 6 (RF27) | Pesquisa títulos por categoria ou autor. | O(T) |
| 7 → 7 e 8 (RF27) | Seleciona títulos com ou sem exemplar disponível ou lista exemplares de uma situação específica. | O(T + E) |

M representa as movimentações históricas, T os registros de títulos percorridos, E os exemplares, U os usuários e K os grupos distintos no período. As estimativas consideram campos de tamanho limitado e acesso médio O(1) aos mapas. Os rankings ordenam todos os grupos antes de aplicar o limite. Os filtros retornam a lista duplamente encadeada do projeto.

---

## Dados de demonstração

Carregados automaticamente na inicialização (todos fictícios):

- **Títulos (ISBN):**
  - `978-0001` — Dom Casmurro
  - `978-0002` — Estruturas de Dados
  - `978-0003` — Clean Code Fictício
  - `978-0004` — Cordel do Sertão
  - `978-0005` — Introdução à Libras
  - `978-0006` — Redes de Computadores
- **Exemplares (patrimônio):** `PAT-0001` a `PAT-0012`, distribuídos entre os títulos acima (ex.: `PAT-0001` e `PAT-0002` são cópias de _Dom Casmurro_; `PAT-0005` é a única cópia de _Clean Code Fictício_).
- **Usuários (matrícula):**
  - `2024001` — Maria
  - `2024002` — João
  - `2024003` — Paula
  - `2024004` — Lucas
- **Regras configuradas em `Main`:**
  - Limite de **3** empréstimos simultâneos
  - Multa de **R$ 1,50** por dia de atraso
  - Prazo de empréstimo de **14 dias**
  - Renovação de **7 dias** (permitida até duas vezes por empréstimo)
  - Prazo para retirar reserva de **2 dias**

---

## Roteiro de demonstração

Siga a sequência abaixo para apresentar as principais funcionalidades do sistema (os números representam as opções dos menus):

1. **Empréstimo:** acesse `3 → 1`, informe matrícula `2024001` e patrimônio `PAT-0003`.
2. **Recusa por indisponibilidade:** acesse `3 → 1`, informe matrícula `2024002` e patrimônio `PAT-0003`. O sistema informa que o exemplar não está disponível.
3. **Fila de reservas:** empreste também `PAT-0004` (`3 → 1` → `2024003`, `PAT-0004`). Em seguida, acesse `5 → 1` e registre `2024002` com ISBN `978-0002` (posição 1) e `2024004` com ISBN `978-0002` (posição 2).
4. **Devolução e atendimento da fila:** acesse `4 → 1` e devolva `PAT-0003`. O exemplar passa automaticamente a ficar reservado para `2024002`.
5. **Consulta de reserva:** verifique o status em `5 → 3 → 2024002`.
6. **Retirada da reserva:** acesse `3 → 3` e informe `2024002` e ISBN `978-0002`.
7. **Atraso e multa:** acesse `8 → 3` e avance **20 dias**. Depois, `4 → 2` lista os empréstimos atrasados (`PAT-0003` e `PAT-0004`, ambos retirados na data atual). Devolva `PAT-0004` em `4 → 1`; a multa de **R$ 9,00** (6 dias de atraso) aparecerá em `6 → 1 → 2024003`.
8. **Bloqueio por multa:** tente realizar um empréstimo com `2024003` (`3 → 1`, `PAT-0001`). A operação é recusada devido à multa pendente.
9. **Desfazer (pilha LIFO):** crie uma operação reversível em `1 → 8 → PAT-0007`, opção `2` (danificado). Depois, `8 → 1` exibe o histórico em ordem LIFO, e `8 → 2` desfaz a última operação reversível (fazendo `PAT-0007` voltar a ficar disponível).
10. **Relatórios:** consulte `7 → 1` (títulos mais emprestados), `7 → 2` (atrasos e multas) e `7 → 4` (indicadores).
11. **Testes automatizados:** execute `TestesRelatorios` (comando na seção de testes) e confira a saída.

---

## Requisitos funcionais e mapeamento

| Requisito                                               | Onde o usuário acessa           | Classe principal                  |
| :------------------------------------------------------ | :------------------------------ | :-------------------------------- |
| **RF01 a RF04** (cadastros e edição)                    | Catálogo `1–3`; Usuários `1–2`  | `Biblioteca`                      |
| **RF05, RF06** (pesquisa, navegação, filtros)     | Catálogo `4, 5, 7`              | `Biblioteca`                      |
| **RF07** (disponibilidade)                              | Catálogo `6`                    | `Biblioteca.disponibilidade`      |
| **RF08, RF09** (empréstimo e bloqueios)                 | Empréstimos `1`                 | `Biblioteca.emprestar`            |
| **RF10, RF11** (devolução e multa simulada)             | Devoluções `1`                  | `Biblioteca.devolver`             |
| **RF12** (renovação)                                    | Empréstimos `2`                 | `Biblioteca.renovar`              |
| **RF13 a RF17** (reservas e fila)                       | Reservas `1–4`; Empréstimos `3` | `Biblioteca`, `Fila`              |
| **RF18** (empréstimos ativos, atrasados e histórico)    | Empréstimos `4`                 | `Biblioteca.emprestimosDoUsuario` |
| **RF19, RF20** (perdido, danificado, manutenção, baixa) | Catálogo `8–10`                 | `Biblioteca`                      |
| **RF21, RF22** (histórico e desfazer)                   | Administração `1–2`             | `Pilha`, `Biblioteca`             |
| **RF23 a RF26** (relatórios e indicadores)              | Relatórios `1–4`                | `ServicoRelatorios`, `ServicoIndicador` |
| **RF27** (filtros) | Relatórios `5–8` | `ServicoFiltro` |
| **RF28** (menus)                                        | Menu principal e submenus       | `MenuConsole`                     |

- **Operações reversíveis (RF22):** cadastro de título, edição de dados bibliográficos, cadastro de exemplar, registro de exemplar como perdido, danificado ou em manutenção, e cancelamento de reserva ainda na fila. Os limites de cada operação estão detalhados em [Explicação do projeto](explicação%20do%20projeto.md) (seção 5.7).

---

## Organização dos pacotes

```text
src/biblioteca/
├── Main.java                    # Ponto de entrada e parâmetros da política
├── modelo/                      # Entidades e estados (Titulo, Exemplar, Usuario, Emprestimo, Reserva, Operacao)
├── estruturas/                  # Lista duplamente encadeada, fila e pilha (implementadas pelo grupo)
├── servico/                     # Regras de negócio (Biblioteca), relatórios, relógio e exceções
├── interfaceconsole/            # Leitura validada da entrada e menus
└── dados/                       # Dados fictícios de demonstração
test/biblioteca/testes/          # Cenários de validação
docs/                            # Explicação do projeto e JavaDoc
```

> **Arquitetura:** A camada `servico` não conhece o console, e a camada `interfaceconsole` não contém regras de negócio. Essa separação permite substituir a interface sem alterar nenhuma regra do sistema.

---

## Limitações conhecidas

A lista completa e suas justificativas estão em [Explicação do projeto](explicação%20do%20projeto.md) (seção 8). As principais são:

- Os dados são mantidos apenas em memória e são perdidos ao encerrar o programa.
- Empréstimos e devoluções não podem ser desfeitos, evitando inconsistências em multas e filas de reserva.
- Não há envio de notificações ao usuário quando uma reserva é liberada; o evento fica registrado apenas no histórico.
- A quitação de multa é simulada, sem controle financeiro de pagamento.
- A verificação de unicidade percorre a lista linearmente ($O(n)$), o que é adequado ao volume da demonstração.

---

## Extensões opcionais

O enunciado lista extensões opcionais que **não foram implementadas** nesta versão:

- Importação de catálogo por arquivo
- Persistência de dados em arquivo
- Recomendação de leitura por categoria
- Emissão de comprovante textual
- Reserva com prazo configurável

A arquitetura em camadas adotada no projeto facilita a inclusão futura de qualquer uma dessas funcionalidades.
