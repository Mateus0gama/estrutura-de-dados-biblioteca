package biblioteca.interfaceconsole;

import biblioteca.estruturas.ListaDuplamenteEncadeada;
import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.Disponibilidade;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;
import biblioteca.servico.CampoBusca;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoAdministracao;
import biblioteca.servico.ServicoCatalogo;

import java.util.Arrays;
import java.util.List;

/**
 * Submenu do catálogo (RF01, RF02, RF04, RF05, RF06 e RF07).
 *
 * <p>Só cuida da <b>interação</b>: as regras ficam no {@link ServicoCatalogo}. A numeração segue
 * o mapeamento do README. A opção 7 está reservada para os filtros (RF27).</p>
 */
public class MenuCatalogo implements Menu {

    /** Opção que encerra o submenu. */
    private static final int OPCAO_VOLTAR = 0;
    /** Maior número de opção aceito. */
    private static final int OPCAO_MAXIMA = 12;

    /** Leitura e escrita no console. */
    private final Entrada entrada;
    /** Serviço que guarda e valida o catálogo. */
    private final ServicoCatalogo servico;
    private final ServicoAdministracao administracao;
    private final MenuAdministracao menuAdministracao;

    /**
     * Cria o submenu.
     *
     * @param entrada           leitura e escrita no console
     * @param servico           serviço que guarda e valida o catálogo
     * @param administracao     registra no histórico as alterações do catálogo
     * @param menuAdministracao usado nas opções 8 a 10
     */
    public MenuCatalogo(Entrada entrada, ServicoCatalogo servico,
                        ServicoAdministracao administracao, MenuAdministracao menuAdministracao) {
        this.entrada = entrada;
        this.servico = servico;
        this.administracao = administracao;
        this.menuAdministracao = menuAdministracao;
    }

    /**
     * Executa o submenu até o usuário escolher voltar (opção 0).
     *
     * @throws IllegalStateException se a entrada do console for encerrada
     */
    @Override
    public void executar() {
        int opcao;
        do {
            exibirOpcoes();
            opcao = entrada.lerInteiro("Escolha uma opção:", OPCAO_VOLTAR, OPCAO_MAXIMA);
            try {
                tratar(opcao);
            } catch (RegraNegocioException e) {
                entrada.erro(e.getMessage());
            }
        } while (opcao != OPCAO_VOLTAR);
    }

    private void exibirOpcoes() {
        entrada.info("");
        entrada.info("===== CATÁLOGO =====");
        entrada.info("1 - Cadastrar título");
        entrada.info("2 - Cadastrar exemplar");
        entrada.info("3 - Editar título");
        entrada.info("4 - Pesquisar títulos");
        entrada.info("5 - Listar e navegar");
        entrada.info("6 - Consultar disponibilidade");
        entrada.info("7 - Filtros (em desenvolvimento)");
        entrada.info("8 - Alterar situação de exemplar");
        entrada.info("9 - Registrar baixa de exemplar");
        entrada.info("10 - Consultar exemplar");
        entrada.info("11 - Remover título");
        entrada.info("12 - Restaurar título removido");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> cadastrarTitulo();
            case 2 -> cadastrarExemplar();
            case 3 -> editarTitulo();
            case 4 -> pesquisar();
            case 5 -> listarOuNavegar();
            case 6 -> consultarDisponibilidade();
            case 7 -> entrada.info("Esta opção ainda está em desenvolvimento.");
            case 8 -> menuAdministracao.alterarSituacaoExemplar();
            case 9 -> menuAdministracao.baixarExemplar();
            case 10 -> menuAdministracao.consultarExemplar();
            case 11 -> removerTitulo();
            case 12 -> restaurarTitulo();
            default -> { /* 0: apenas volta */ }
        }
    }

    // --------------------------------------------------------------- ações

    private void cadastrarTitulo() {
        entrada.info("--- Cadastrar título ---");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código:");
        servico.verificarIsbnLivre(isbn);
        DadosBibliograficos dados = new DadosBibliograficos(
                entrada.lerTextoObrigatorio("Título:"),
                entrada.lerTextoOpcional("Subtítulo (opcional):"),
                entrada.lerTextoObrigatorio("Autor:"),
                entrada.lerTextoObrigatorio("Editora:"),
                entrada.lerInteiro("Ano:", ServicoCatalogo.ANO_MINIMO, servico.anoMaximo()),
                entrada.lerTextoObrigatorio("Categoria:"),
                separarPalavras(entrada.lerTextoOpcional("Palavras-chave (separadas por vírgula):")));
        Titulo criado = administracao.cadastrarTitulo(isbn, dados);
        entrada.info("Título cadastrado com sucesso:");
        exibirDetalhe(criado);
    }

    private void cadastrarExemplar() {
        entrada.info("--- Cadastrar exemplar ---");
        Titulo titulo = lerTitulo();
        entrada.info("Título: " + titulo.getNomeCompleto());
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial:");

        EstadoConservacao[] estados = EstadoConservacao.values();
        for (int i = 0; i < estados.length; i++) {
            entrada.info((i + 1) + " - " + estados[i].getDescricao());
        }
        EstadoConservacao estado =
                estados[entrada.lerInteiro("Estado de conservação:", 1, estados.length) - 1];

        Exemplar criado = administracao.cadastrarExemplar(titulo.getIsbn(), codigo, estado);
        entrada.info("Exemplar cadastrado com sucesso: " + criado);
    }

    private void editarTitulo() {
        entrada.info("--- Editar título ---");
        Titulo titulo = lerTitulo();
        DadosBibliograficos atual = titulo.getDados();
        exibirDetalhe(titulo);
        entrada.info("Digite o novo valor ou apenas ENTER para manter o atual. O ISBN não pode ser alterado.");
        entrada.info("Para apagar o subtítulo ou as palavras-chave, digite - (traço).");

        DadosBibliograficos novos = new DadosBibliograficos(
                lerOuManter("Título", atual.titulo()),
                apagarSeTraco(lerOuManter("Subtítulo", atual.subtitulo())),
                lerOuManter("Autor", atual.autor()),
                lerOuManter("Editora", atual.editora()),
                lerAnoOuManter(atual.ano()),
                lerOuManter("Categoria", atual.categoria()),
                separarPalavras(apagarSeTraco(
                        lerOuManter("Palavras-chave", String.join(", ", atual.palavrasChave())))));

        if (novos.equals(atual)) {
            entrada.info("Nenhum dado foi alterado.");
            return;
        }
        administracao.editarTitulo(titulo.getIsbn(), novos);
        entrada.info("Dados atualizados com sucesso:");
        exibirDetalhe(titulo);
    }

    private void pesquisar() {
        entrada.info("--- Pesquisar títulos ---");
        CampoBusca[] campos = CampoBusca.values();
        for (int i = 0; i < campos.length; i++) {
            entrada.info((i + 1) + " - " + campos[i].getDescricao());
        }
        CampoBusca campo = campos[entrada.lerInteiro("Pesquisar por:", 1, campos.length) - 1];
        ListaDuplamenteEncadeada<Titulo> encontrados =
                servico.pesquisar(campo, entrada.lerTextoObrigatorio("Termo:"));
        if (encontrados.estaVazia()) {
            entrada.info("Nenhum título encontrado.");
            return;
        }
        exibirLista(encontrados, encontrados.tamanho());
    }

    private void listarOuNavegar() {
        if (servico.quantidade() == 0) {
            entrada.info("Nenhum título cadastrado.");
            return;
        }
        entrada.info("--- Listar e navegar ---");
        entrada.info("1 - Do primeiro ao último");
        entrada.info("2 - Do último ao primeiro");
        entrada.info("3 - Título a título");
        switch (entrada.lerInteiro("Escolha uma opção:", 1, 3)) {
            case 1 -> exibirLista(servico.listar(), servico.quantidade());
            case 2 -> exibirLista(servico.listarDoFimAoInicio(), servico.quantidade());
            default -> navegar();
        }
    }

    private void navegar() {
        ListaDuplamenteEncadeada<Titulo>.Cursor cursor = servico.navegar();
        int opcao;
        do {
            entrada.info("");
            exibirDetalhe(cursor.atual());
            opcao = entrada.lerInteiro("1 - Anterior | 2 - Próximo | 0 - Sair:", 0, 2);
            if (opcao == 1 && !cursor.voltar()) {
                entrada.info("Este já é o primeiro título.");
            } else if (opcao == 2 && !cursor.avancar()) {
                entrada.info("Este já é o último título.");
            }
        } while (opcao != 0);
    }

    private void consultarDisponibilidade() {
        entrada.info("--- Consultar disponibilidade ---");
        Titulo titulo = lerTitulo();
        Disponibilidade d = servico.consultarDisponibilidade(titulo.getIsbn());
        entrada.info(titulo.getNomeCompleto());
        entrada.info("  Total         : " + d.total());
        entrada.info("  Disponíveis   : " + d.disponiveis());
        entrada.info("  Emprestados   : " + d.emprestados());
        entrada.info("  Reservados    : " + d.reservados());
        entrada.info("  Em manutenção : " + d.emManutencao());
        entrada.info("  Danificados   : " + d.danificados());
        entrada.info("  Perdidos      : " + d.perdidos());
    }

    private void removerTitulo() {
        entrada.info("--- Remover título ---");
        Titulo titulo = lerTitulo();
        if (entrada.confirmar("Remover \"" + titulo.getNomeCompleto() + "\"?")) {
            administracao.removerTitulo(titulo.getIsbn());
            entrada.info("Título removido. Ele pode ser restaurado na opção 12.");
        } else {
            entrada.info("Nenhum título foi removido.");
        }
    }

    private void restaurarTitulo() {
        entrada.info("--- Restaurar título removido ---");
        Titulo titulo = administracao.restaurarTitulo(entrada.lerTextoObrigatorio("ISBN/código:"));
        entrada.info("Título restaurado: " + titulo);
    }

    // --------------------------------------------------------------- apoio

    private Titulo lerTitulo() {
        return servico.obterPorIsbn(entrada.lerTextoObrigatorio("ISBN/código do título:"));
    }

    private void exibirLista(Iterable<Titulo> titulos, int quantidade) {
        entrada.info(String.format("%-17s %-45s %-20s %-12s %s",
                "ISBN/CÓDIGO", "TÍTULO", "AUTOR", "CATEGORIA", "ANO"));
        for (Titulo titulo : titulos) {
            DadosBibliograficos dados = titulo.getDados();
            entrada.info(String.format("%-17s %-45s %-20s %-12s %d",
                    cortar(titulo.getIsbn(), 17),
                    cortar(titulo.getNomeCompleto(), 45),
                    cortar(dados.autor(), 20),
                    cortar(dados.categoria(), 12),
                    dados.ano()));
        }
        entrada.info("Total: " + quantidade + " título(s).");
    }

    private void exibirDetalhe(Titulo titulo) {
        DadosBibliograficos dados = titulo.getDados();
        entrada.info("  ISBN/código    : " + titulo.getIsbn());
        entrada.info("  Título         : " + titulo.getNomeCompleto());
        entrada.info("  Autor          : " + dados.autor());
        entrada.info("  Editora        : " + dados.editora());
        entrada.info("  Ano            : " + dados.ano());
        entrada.info("  Categoria      : " + dados.categoria());
        entrada.info("  Palavras-chave : " + String.join(", ", dados.palavrasChave()));
        for (Exemplar exemplar : titulo.getExemplares()) {
            entrada.info("  Exemplar       : " + exemplar);
        }
    }

    private String lerOuManter(String campo, String atual) {
        String texto = entrada.lerTextoOpcional(campo + " [" + atual + "]:");
        return texto.isEmpty() ? atual : texto;
    }

    /** Repete a pergunta até receber um ano válido ou ENTER, para não perder o que já foi digitado. */
    private int lerAnoOuManter(int atual) {
        while (true) {
            String texto = lerOuManter("Ano", String.valueOf(atual));
            try {
                int ano = Integer.parseInt(texto);
                if (ano >= ServicoCatalogo.ANO_MINIMO && ano <= servico.anoMaximo()) {
                    return ano;
                }
            } catch (NumberFormatException e) {
                // Não é um número: cai na mensagem abaixo e pergunta de novo.
            }
            entrada.erro("Digite um ano entre " + ServicoCatalogo.ANO_MINIMO + " e "
                    + servico.anoMaximo() + ".");
        }
    }

    /** Corta textos longos para não desalinhar a tabela da listagem. */
    private static String cortar(String texto, int limite) {
        return texto.length() <= limite ? texto : texto.substring(0, limite - 1) + "…";
    }

    /** O traço é o modo de esvaziar um campo opcional, já que ENTER mantém o valor atual. */
    private static String apagarSeTraco(String texto) {
        return texto.equals("-") ? "" : texto;
    }

    private static List<String> separarPalavras(String texto) {
        return Arrays.asList(texto.split(","));
    }
}
