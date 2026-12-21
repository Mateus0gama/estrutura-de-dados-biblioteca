package biblioteca.interfaceconsole;

import biblioteca.modelo.Emprestimo;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoFiltro;
import biblioteca.servico.ServicoIndicador;
import biblioteca.servico.ServicoRelatorio;

import java.util.List;

/**
 * Submenu de relatórios, indicadores e filtros.
 * Contempla os requisitos RF23 a RF27.
 */
public class MenuRelatorios implements Menu {

    private final Entrada entrada;
    private final ServicoCatalogo catalogo;
    private final ServicoFiltro filtro;
    private final ServicoIndicador indicador;
    private final ServicoRelatorio relatorio;

    public MenuRelatorios(
            Entrada entrada,
            ServicoCatalogo catalogo) {

        this(entrada, catalogo, null);
    }

    public MenuRelatorios(
            Entrada entrada,
            ServicoCatalogo catalogo,
            ServicoRelatorio relatorio) {

        this.entrada = entrada;
        this.catalogo = catalogo;
        this.filtro = new ServicoFiltro(catalogo);
        this.indicador = new ServicoIndicador(catalogo);
        this.relatorio = relatorio;
    }

    @Override
    public void executar() {

        while (true) {

            entrada.info("""

                    ===== RELATÓRIOS E INDICADORES =====
                    1. Títulos mais emprestados
                    2. Empréstimos atrasados e multas
                    3. Usuários com mais empréstimos
                    4. Indicadores do acervo
                    5. Filtrar por categoria
                    6. Filtrar por autor
                    7. Filtrar por disponibilidade
                    8. Filtrar por situação do exemplar
                    0. Voltar
                    """);

            int opcao = entrada.lerInteiro(
                    "Escolha uma opção: ", 0, 8);

            if (opcao == 0) {
                return;
            }

            try {

                switch (opcao) {

                    case 1 -> rankingTitulos();

                    case 2 -> exibirAtrasosEMultas();

                    case 3 -> rankingUsuarios();

                    case 4 -> exibirIndicadores();

                    case 5 -> listarTitulos(
                            filtro.porCategoria(
                                    entrada.lerTextoObrigatorio(
                                            "Categoria: ")));

                    case 6 -> listarTitulos(
                            filtro.porAutor(
                                    entrada.lerTextoObrigatorio(
                                            "Autor: ")));

                    case 7 -> filtrarDisponibilidade();

                    case 8 -> filtrarSituacao();
                }

            } catch (RegraNegocioException e) {

                entrada.erro(e.getMessage());
            }

            entrada.pausar();
        }
    }

    /**
     * RF26 - Apresenta os indicadores do catálogo.
     */
    private void exibirIndicadores() {

        var dados = indicador.calcular();

        entrada.info("\n===== INDICADORES DO ACERVO =====");

        entrada.info("Títulos cadastrados: "
                + dados.titulosCadastrados());

        entrada.info("Exemplares no acervo: "
                + dados.totalExemplares());

        entrada.info("Disponíveis: " + dados.disponiveis());

        entrada.info("Emprestados: " + dados.emprestados());

        entrada.info("Reservados: " + dados.reservados());

        entrada.info("Em manutenção: " + dados.emManutencao());

        entrada.info("Danificados: " + dados.danificados());

        entrada.info("Perdidos: " + dados.perdidos());

        entrada.info("Baixados: " + dados.baixados());

        entrada.info("Total de registros: "
                + dados.totalRegistros());
    }

    /**
     * RF27 - Exibe os títulos encontrados.
     */
    private void listarTitulos(Iterable<Titulo> titulos) {

        int quantidade = 0;

        for (Titulo titulo : titulos) {

            entrada.info(titulo.toString());
            quantidade++;
        }

        if (quantidade == 0) {
            entrada.info("Nenhum título encontrado.");
        }

        entrada.info("Total encontrado: " + quantidade);
    }

    private void filtrarDisponibilidade() {

        entrada.info("1. Com exemplares disponíveis");
        entrada.info("2. Sem exemplares disponíveis");

        int opcao = entrada.lerInteiro(
                "Escolha: ", 1, 2);

        listarTitulos(
                filtro.porDisponibilidade(opcao == 1));
    }

    private void filtrarSituacao() {

        Exemplar.Situacao[] situacoes =
                Exemplar.Situacao.values();

        for (int i = 0; i < situacoes.length; i++) {

            entrada.info((i + 1) + ". "
                    + situacoes[i].getDescricao());
        }

        int opcao = entrada.lerInteiro(
                "Escolha a situação: ",
                1, situacoes.length);

        int quantidade = 0;

        for (Exemplar exemplar :
                filtro.porSituacao(situacoes[opcao - 1])) {

            entrada.info(
                    exemplar.getTitulo().getNomeCompleto()
                            + " | " + exemplar);

            quantidade++;
        }

        if (quantidade == 0) {
            entrada.info("Nenhum exemplar encontrado.");
        }

        entrada.info("Total encontrado: " + quantidade);
    }

    private boolean verificarRelatorio() {

        if (relatorio == null) {

            entrada.info(
                    "O serviço de empréstimos ainda "
                            + "não está integrado.");

            return false;
        }

        return true;
    }

    /**
     * RF23 - Exibe o ranking por período.
     */
    private void rankingTitulos() {

        if (!verificarRelatorio()) {
            return;
        }

        var inicio = entrada.lerData("Data inicial: ");
        var fim = entrada.lerData("Data final: ");

        List<ServicoRelatorio.Ranking> ranking =
                relatorio.titulosMaisEmprestados(inicio, fim);

        int posicao = 1;

        for (var item : ranking) {

            String nome = item.identificador();

            try {

                nome = catalogo.obterPorIsbn(
                        item.identificador()).getNomeCompleto();

            } catch (RegraNegocioException e) {

                // Preserva o ISBN caso o título
                // não esteja mais no catálogo.
            }

            entrada.info(posicao++ + ". " + nome
                    + " | Empréstimos: " + item.quantidade());
        }

        if (ranking.isEmpty()) {
            entrada.info("Nenhum empréstimo no período.");
        }
    }

    /**
     * RF24 - Exibe atrasos e valores de multas.
     */
    private void exibirAtrasosEMultas() {

        if (!verificarRelatorio()) {
            return;
        }

        entrada.info("\n===== EMPRÉSTIMOS ATRASADOS =====");

        var atrasos = relatorio.emprestimosAtrasados();

        for (var atraso : atrasos) {

            Emprestimo e = atraso.emprestimo();

            entrada.info(
                    "Matrícula: " + e.getMatricula()
                            + " | Exemplar: " + e.getPatrimonio()
                            + " | Dias de atraso: " + atraso.diasAtraso()
                            + " | Multa estimada: R$ "
                            + atraso.multaEstimada());
        }

        if (atrasos.isEmpty()) {
            entrada.info("Nenhum empréstimo atrasado.");
        }

        entrada.info("\n===== MULTAS REGISTRADAS =====");

        var multas = relatorio.multasRegistradas();

        for (Emprestimo e : multas) {

            entrada.info(
                    "Matrícula: " + e.getMatricula()
                            + " | Multa: R$ " + e.getMulta());
        }

        if (multas.isEmpty()) {
            entrada.info("Nenhuma multa registrada.");
        }
    }

    /**
     * RF25 - Exibe o ranking dos usuários.
     */
    private void rankingUsuarios() {

        if (!verificarRelatorio()) {
            return;
        }

        var ranking = relatorio.usuariosMaisEmprestimos();

        int posicao = 1;

        for (var item : ranking) {

            entrada.info(posicao++
                    + ". Matrícula: " + item.identificador()
                    + " | Empréstimos: " + item.quantidade());
        }

        if (ranking.isEmpty()) {
            entrada.info("Nenhum empréstimo registrado.");
        }
    }
}