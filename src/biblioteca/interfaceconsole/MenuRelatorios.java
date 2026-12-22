package biblioteca.interfaceconsole;

import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoFiltro;
import biblioteca.servico.ServicoIndicador;
import biblioteca.servico.ServicoRelatorios;

/**
 * Menu de relatórios, indicadores e filtros.
 * Responsável pelos requisitos RF23 a RF27.
 */
public class MenuRelatorios implements Menu {

    private final Entrada entrada;
    private final ServicoFiltro filtro;
    private final ServicoIndicador indicador;
    private final ServicoRelatorios relatorio;

    public MenuRelatorios(
            Entrada entrada,
            ServicoCatalogo catalogo,
            ServicoRelatorios relatorio) {

        this.entrada = entrada;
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
     * RF23 - Ranking de títulos mais emprestados.
     */
    private void rankingTitulos() {

        entrada.info("\n===== TÍTULOS MAIS EMPRESTADOS =====");

        exibirRanking(true);
    }

    /** RF23 e RF25 usam o mesmo período inclusivo e limite de resultados. */
    private void exibirRanking(boolean porTitulo) {
        var inicio = entrada.lerData("Data inicial (dd/mm/aaaa): ");
        var fim = entrada.lerData("Data final (dd/mm/aaaa): ");

        int limite = entrada.lerInteiro(
                "Quantidade de resultados: ",
                1, Integer.MAX_VALUE);

        var ranking = porTitulo
                ? relatorio.titulosMaisEmprestados(inicio, fim, limite)
                : relatorio.usuariosComMaisEmprestimos(inicio, fim, limite);

        int posicao = 1;

        for (var item : ranking) {

            entrada.info(posicao++ + ". "
                    + item.descricao()
                    + " | Empréstimos: "
                    + item.quantidade());
        }

        if (ranking.isEmpty()) {
            entrada.info("Nenhum empréstimo no período.");
        }
    }

    /**
     * RF24 - Empréstimos atrasados e multas pendentes.
     */
    private void exibirAtrasosEMultas() {

        entrada.info("\n===== EMPRÉSTIMOS ATRASADOS =====");

        var atrasos = relatorio.emprestimosAtrasados();

        for (var emprestimo : atrasos) {

            entrada.info(
                    "Matrícula: " + emprestimo.getMatricula()
                            + " | Exemplar: "
                            + emprestimo.getPatrimonio()
                            + " | Prazo: "
                            + emprestimo.getDataPrevista());
        }

        if (atrasos.isEmpty()) {
            entrada.info("Nenhum empréstimo atrasado.");
        }

        entrada.info("\n===== MULTAS PENDENTES =====");

        var devedores =
                relatorio.usuariosComMultaPendente();

        for (var usuario : devedores) {

            entrada.info(
                    "Usuário: " + usuario.getNome()
                            + " | Matrícula: "
                            + usuario.getMatricula()
                            + " | Multa pendente: R$ "
                            + usuario.getMultaPendente().toPlainString().replace('.', ','));
        }

        if (devedores.isEmpty()) {
            entrada.info("Nenhuma multa pendente.");
        }
    }

    /**
     * RF25 - Ranking de usuários com mais empréstimos.
     */
    private void rankingUsuarios() {

        entrada.info("\n===== USUÁRIOS COM MAIS EMPRÉSTIMOS =====");

        exibirRanking(false);
    }

    /**
     * RF26 - Indicadores gerais do acervo.
     */
    private void exibirIndicadores() {

        var dados = indicador.calcular();

        entrada.info("\n===== INDICADORES DO ACERVO =====");

        entrada.info("Títulos cadastrados: "
                + dados.titulosCadastrados());

        entrada.info("Exemplares no acervo: "
                + dados.totalExemplares());

        entrada.info("Disponíveis: "
                + dados.disponiveis());

        entrada.info("Emprestados: "
                + dados.emprestados());

        entrada.info("Reservados: "
                + dados.reservados());

        entrada.info("Em manutenção: "
                + dados.emManutencao());

        entrada.info("Danificados: "
                + dados.danificados());

        entrada.info("Perdidos: "
                + dados.perdidos());

        entrada.info("Baixados: "
                + dados.baixados());

        entrada.info("Total de registros: "
                + dados.totalRegistros());
    }

    /**
     * RF27 - Exibe os títulos encontrados.
     */
    private void listarTitulos(Iterable<Titulo> titulos) {

        entrada.info("\n===== RESULTADO DA PESQUISA =====");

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

    /**
     * RF27 - Filtro por disponibilidade.
     */
    private void filtrarDisponibilidade() {

        entrada.info("1. Com exemplares disponíveis");
        entrada.info("2. Sem exemplares disponíveis");

        int opcao = entrada.lerInteiro(
                "Escolha: ", 1, 2);

        listarTitulos(
                filtro.porDisponibilidade(opcao == 1));
    }

    /**
     * RF27 - Filtro pela situação dos exemplares.
     */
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
}
