Sistema de Gestão de Biblioteca Universitária

Projeto do Grupo 2 da disciplina Algoritmos e Estruturas de Dados I (Bacharelado em Sistemas de Informação, IFS Sergipe). Aplicação de console em Java, com dados fictícios mantidos em memória.

O sistema modela o ciclo de vida dos exemplares e das solicitações dos usuários. As três estruturas exigidas, lista duplamente encadeada, fila e pilha, são implementadas pelo próprio grupo e usadas nas regras reais do sistema.

Explicação completa das estruturas, das decisões de projeto e da complexidade: docs/EXPLICACAO_DO_PROJETO.md
Documentação do código (JavaDoc): docs/javadoc/index.html
Requisitos de ambiente
JDK 17 ou superior. O projeto foi testado com o JDK 21. O código usa record, switch com seta e Optional, todos disponíveis a partir do Java 17.
Nenhuma biblioteca externa é necessária.

Para verificar a versão instalada:

bash
javac -version
Compilação

Execute a partir da pasta raiz do projeto (a que contém src/, test/ e README.md).

Linux e macOS:

bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src test -name "\*.java")

Windows (PowerShell ou Prompt de Comando):

bat
mkdir out
dir /s /b src\*.java test\*.java > fontes.txt
javac -encoding UTF-8 -d out @fontes.txt

A compilação deve terminar sem erros nem avisos.

Execução

Linux e macOS:

bash
java -Dstdout.encoding=UTF-8 -cp out biblioteca.Main

Windows: antes de executar, ative a codificação UTF-8 no terminal, para que os acentos apareçam corretamente:

bat
chcp 65001
java -Dstdout.encoding=UTF-8 -cp out biblioteca.Main

Ao iniciar, o sistema carrega os dados de demonstração (seção abaixo) e mostra o menu principal. Digite o número da opção e pressione ENTER. A opção 0 volta ao menu anterior ou encerra o programa.

Testes de validação

O arquivo test/biblioteca/testes/CenariosValidacao.java executa os 15 cenários, incluindo os sete obrigatórios da seção 7 do enunciado:

bash
java -cp out biblioteca.testes.CenariosValidacao

A saída esperada é uma linha [OK] para cada cenário e, no final, Resultado: 15 aprovado(s), 0 reprovado(s). O programa termina com código 1 se algum cenário falhar.

Dados de demonstração

Carregados automaticamente. Todos são fictícios.

Títulos (ISBN): 978-0001 Dom Casmurro · 978-0002 Estruturas de Dados · 978-0003 Clean Code Fictício · 978-0004 Cordel do Sertão · 978-0005 Introdução à Libras · 978-0006 Redes de Computadores

Exemplares (patrimônio): PAT-0001 a PAT-0012, distribuídos pelos títulos acima. Exemplo: PAT-0001 e PAT-0002 são cópias de Dom Casmurro; PAT-0005 é a única cópia de Clean Code Fictício.

Usuários (matrícula): 2024001 Maria · 2024002 João · 2024003 Paula · 2024004 Lucas

Regras configuradas em Main: limite de 3 empréstimos simultâneos; multa de R$ 1,50 por dia de atraso; prazo de empréstimo de 14 dias; renovação de 7 dias (uma vez); prazo para retirar reserva de 2 dias.

Roteiro de demonstração

Siga esta sequência para mostrar as principais funcionalidades. Os números são as opções dos menus.

Empréstimo. 3 → 1 → matrícula 2024001, patrimônio PAT-0003.
Recusa. 3 → 1 → matrícula 2024002, patrimônio PAT-0003. O sistema informa que o exemplar não está disponível.
Fila de reservas. Empreste também PAT-0004 (3 → 1 → 2024003, PAT-0004). Depois, 5 → 1 → 2024002 com ISBN 978-0002 (posição 1) e 2024004 com ISBN 978-0002 (posição 2).
Devolução e atendimento da fila. 4 → 1 → PAT-0003. O exemplar passa a ficar reservado para 2024002. Consulte com 5 → 3 → 2024002.
Retirada da reserva. 3 → 3 → 2024002, ISBN 978-0002.
Atraso e multa. 8 → 3 → avance 20 dias. Depois 4 → 2 lista os atrasados (aparecem PAT-0003 e PAT-0004, porque ambos foram retirados na data de hoje). Devolva PAT-0004 com 4 → 1. A multa de R$ 9,00 (6 dias de atraso) aparece em 6 → 1 → 2024003.
Bloqueio. Tente emprestar com 2024003 (3 → 1, PAT-0001). A operação é recusada porque há multa pendente.
Desfazer. Primeiro, crie uma operação reversível: 1 → 8 → PAT-0007, opção 2 (danificado). Depois, 8 → 1 mostra o histórico em ordem LIFO, e 8 → 2 desfaz a última operação reversível (o exemplar PAT-0007 volta a ficar disponível).
Relatórios. 7 → 1 (títulos mais emprestados), 7 → 2 (atrasos e multas), 7 → 4 (indicadores).
Testes. Rode CenariosValidacao (comando acima) e mostre a saída.
Requisitos funcionais e onde estão
Requisito Onde o usuário acessa Classe principal
RF01 a RF04 (cadastros e edição) Catálogo 1–3; Usuários 1–2 Biblioteca
RF05, RF06, RF27 (pesquisa, navegação, filtros) Catálogo 4, 5, 7 Biblioteca
RF07 (disponibilidade) Catálogo 6 Biblioteca.disponibilidade
RF08, RF09 (empréstimo e bloqueios) Empréstimos 1 Biblioteca.emprestar
RF10, RF11 (devolução e multa simulada) Devoluções 1 Biblioteca.devolver
RF12 (renovação) Empréstimos 2 Biblioteca.renovar
RF13 a RF17 (reservas e fila) Reservas 1–4; Empréstimos 3 Biblioteca, Fila
RF18 (empréstimos ativos, atrasados e histórico) Empréstimos 4 Biblioteca.emprestimosDoUsuario
RF19, RF20 (perdido, danificado, manutenção, baixa) Catálogo 8–10 Biblioteca
RF21, RF22 (histórico e desfazer) Administração 1–2 Pilha, Biblioteca
RF23 a RF26 (relatórios e indicadores) Relatórios 1–4 Relatorios
RF28 (menus) Menu principal e submenus MenuConsole

Operações reversíveis (RF22): cadastro de título, edição de dados bibliográficos, cadastro de exemplar, registro de exemplar como perdido, danificado ou em manutenção, e cancelamento de reserva ainda na fila. Os limites de cada uma estão em docs/EXPLICACAO_DO_PROJETO.md, seção 5.7.

Organização dos pacotes
text
src/biblioteca/
├── Main.java ponto de entrada e parâmetros da política
├── modelo/ entidades e estados (Titulo, Exemplar, Usuario, Emprestimo, Reserva, Operacao)
├── estruturas/ lista duplamente encadeada, fila e pilha (implementadas pelo grupo)
├── servico/ regras de negócio (Biblioteca), relatórios, relógio e exceções
├── interfaceconsole/ leitura validada da entrada e menus
└── dados/ dados fictícios de demonstração
test/biblioteca/testes/ cenários de validação
docs/ explicação do projeto e JavaDoc

A camada servico não conhece o console. A camada interfaceconsole não contém regras. Essa separação é o que permite trocar a interface sem alterar as regras.

Limitações conhecidas

Lista completa e justificativas em docs/EXPLICACAO_DO_PROJETO.md, seção 8. As mais importantes:

Os dados são mantidos apenas em memória e se perdem ao encerrar o programa.
Empréstimos e devoluções não podem ser desfeitos, para não deixar multas e filas inconsistentes.
Não há notificações ao usuário quando uma reserva é liberada; o evento fica apenas no histórico.
A quitação de multa é simulada, sem controle de pagamento.
A verificação de unicidade percorre a lista (O(n)), o que é adequado ao volume da demonstração.
Extensões opcionais

O enunciado lista extensões opcionais. Nenhuma foi implementada nesta versão: importação de catálogo por arquivo, persistência em arquivo, recomendação de leitura por categoria, comprovante textual e reserva com prazo configurável. A arquitetura em camadas facilita a inclusão de qualquer uma delas.
