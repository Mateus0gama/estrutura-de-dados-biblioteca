package biblioteca.testes;

import biblioteca.dados.DadosCatalogo;
import biblioteca.dados.DadosUsuarios;
import biblioteca.servico.PoliticaBiblioteca;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoEmprestimo;
import biblioteca.servico.ServicoHistorico;
import biblioteca.servico.ServicoRelatorios;
import biblioteca.servico.ServicoReserva;
import biblioteca.servico.ServicoUsuario;

import java.time.LocalDate;
import java.util.List;
import biblioteca.modelo.Disponibilidade;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.modelo.Titulo;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoFiltro;
import biblioteca.servico.ServicoIndicador;

/**
 * Testes de integração dos relatórios, indicadores e filtros (RF23 a RF27).
 */
public class TestesRelatorios {

    public static void main(String[] args) {

        Relogio relogio = new Relogio(LocalDate.of(2026, 3, 1));

        ServicoCatalogo catalogo =
                new ServicoCatalogo(relogio);

        testarCatalogoVazio(catalogo);

        DadosCatalogo.carregar(catalogo);

        testarIndicadores(catalogo);
        testarFiltros(catalogo);
        testarMovimentacoes(catalogo, relogio);

        System.out.println(
                "Todos os testes foram concluídos com sucesso!");
    }

    private static void testarMovimentacoes(ServicoCatalogo catalogo, Relogio relogio) {
        var usuarios = new ServicoUsuario();
        DadosUsuarios.carregar(usuarios);
        var reservas = new ServicoReserva(catalogo, usuarios, relogio);
        var emprestimos = new ServicoEmprestimo(catalogo, usuarios, reservas,
                new ServicoHistorico(relogio), relogio, PoliticaBiblioteca.padrao());
        var relatorios = new ServicoRelatorios(catalogo, usuarios, emprestimos);
        var inicio = relogio.hoje();
        verificar(relatorios.titulosMaisEmprestados(inicio, inicio, 5).isEmpty(),
                "O histórico inicial deve estar vazio.");
        emprestimos.emprestar("2024001", "PAT-0001");
        emprestimos.devolver("PAT-0001");
        relogio.avancarDias(1);
        var fim = relogio.hoje();
        var aberto = emprestimos.emprestar("2024002", "PAT-0002");
        emprestimos.emprestar("2024001", "PAT-0003");
        emprestimos.devolver("PAT-0003");

        verificar(relatorios.titulosMaisEmprestados(inicio, fim, 1).equals(
                        List.of(new ServicoRelatorios.ItemRanking("Dom Casmurro", 2))),
                "RF23 deve agrupar exemplares por ISBN e respeitar o limite.");
        var empate = relatorios.titulosMaisEmprestados(fim, fim, 5);
        verificar(empate.size() == 2 && empate.get(0).descricao().equals("Dom Casmurro")
                && empate.get(0).quantidade() == 1, "Período de um dia ou desempate incorreto.");
        var ranking = relatorios.usuariosComMaisEmprestimos(inicio, fim, 5);
        verificar(ranking.size() == 2 && ranking.get(0).descricao().equals("Maria (2024001)")
                        && ranking.get(0).quantidade() == 2 && ranking.get(1).quantidade() == 1,
                "RF25 deve incluir as devoluções no histórico.");
        try {
            relatorios.usuariosComMaisEmprestimos(fim, inicio, 1);
            throw new AssertionError("Período invertido aceito.");
        } catch (RegraNegocioException esperada) {
            verificar(esperada.getMessage().contains("data final"), "Erro inesperado de período.");
        }

        relogio.definirHoje(aberto.getDataPrevista());
        verificar(relatorios.emprestimosAtrasados().isEmpty(), "Ainda está no prazo.");
        relogio.avancarDias(1);
        verificar(relatorios.emprestimosAtrasados().equals(List.of(aberto))
                && relatorios.usuariosComMultaPendente().isEmpty(), "RF24 antes da devolução.");
        var multa = emprestimos.devolver("PAT-0002");
        var devedores = relatorios.usuariosComMultaPendente();
        verificar(relatorios.emprestimosAtrasados().isEmpty() && devedores.size() == 1
                        && devedores.get(0).getMatricula().equals("2024002")
                        && devedores.get(0).getMultaPendente().compareTo(multa) == 0,
                "RF24 deve mostrar o saldo lançado na devolução.");
        emprestimos.quitarMulta("2024002");
        verificar(relatorios.usuariosComMultaPendente().isEmpty(), "Multa quitada ainda pendente.");

        // RF13 estrito: só é possível entrar na fila de reservas quando não há exemplar disponível.
        emprestimos.emprestar("2024001", "PAT-0001");
        emprestimos.emprestar("2024002", "PAT-0002");
        reservas.reservar("2024003", "978-0001");
        reservas.reservar("2024004", "978-0001");
        verificar(new ServicoFiltro(catalogo).porDisponibilidade(false).tamanho() == 1,
                "RF27 deve refletir as reservas.");

        // Devoluções liberam os exemplares e atendem a fila FIFO (2024003 e 2024004 viram ATENDIDA).
        emprestimos.devolver("PAT-0001");
        emprestimos.devolver("PAT-0002");
        relogio.avancarDias(3);
        verificar(reservas.expirarTodasReservasVencidas() == 2, "Expiração simultânea incorreta.");
        verificar(reservas.consultarReservasPorUsuario("2024003").get(0).getSituacao()
                == Reserva.Situacao.EXPIRADA, "Reserva expirada ausente do histórico.");

        // Re-ocupa os exemplares para permitir nova fila e validar retirada/atendimento após expiração.
        var inicioPos = relogio.hoje();
        emprestimos.emprestar("2024001", "PAT-0001");
        emprestimos.emprestar("2024002", "PAT-0002");
        reservas.reservar("2024003", "978-0001");
        reservas.reservar("2024004", "978-0001");
        emprestimos.devolver("PAT-0001");
        emprestimos.devolver("PAT-0002");

        var retirada = emprestimos.retirarReserva("2024003", "978-0001");
        verificar(retirada.getPatrimonio().equals("PAT-0001")
                && reservas.obterAtendidaPara("2024004", "978-0001").orElseThrow()
                .getCodigoExemplar().equals("PAT-0002"), "Ordem FIFO após expiração.");
        verificar(reservas.consultarReservasPorUsuario("2024003").stream()
                        .anyMatch(r -> r.getSituacao() == Reserva.Situacao.RETIRADA),
                "Retirada ausente do histórico.");

        verificar(relatorios.titulosMaisEmprestados(inicioPos, relogio.hoje(), 5)
                        .equals(List.of(new ServicoRelatorios.ItemRanking("Dom Casmurro", 3))),
                "RF23 deve contar os empréstimos/retiradas efetivadas no período.");
        var dados = relatorios.indicadoresAcervo().exemplaresPorSituacao();
        verificar(dados.get(Exemplar.Situacao.EMPRESTADO) == 1
                && dados.get(Exemplar.Situacao.RESERVADO) == 1
                && dados.get(Exemplar.Situacao.DISPONIVEL) == 10, "RF26 após retirada.");
        System.out.println("Teste de movimentações e relatórios: OK");
    }

    private static void testarCatalogoVazio(
            ServicoCatalogo catalogo) {

        ServicoIndicador indicador =
                new ServicoIndicador(catalogo);

        var resultado = indicador.calcular();

        verificar(resultado.titulosCadastrados() == 0,
                "O catálogo vazio não deve possuir títulos.");

        verificar(resultado.totalRegistros() == 0,
                "O catálogo vazio não deve possuir exemplares.");

        System.out.println("Teste de catálogo vazio: OK");
    }

    private static void testarIndicadores(
            ServicoCatalogo catalogo) {

        ServicoIndicador indicador =
                new ServicoIndicador(catalogo);

        var resultado = indicador.calcular();

        int totalEsperado = 0;
        int baixadosEsperados = 0;

        for (Titulo titulo : catalogo.listar()) {

            totalEsperado += Disponibilidade.de(titulo).total();

            baixadosEsperados += titulo.contar(
                    Exemplar.Situacao.BAIXADO);
        }

        verificar(
                resultado.titulosCadastrados()
                        == catalogo.quantidade(),
                "Quantidade de títulos incorreta.");

        verificar(
                resultado.totalExemplares()
                        == totalEsperado,
                "Quantidade de exemplares incorreta.");

        verificar(
                resultado.baixados() == baixadosEsperados,
                "Quantidade de baixados incorreta.");

        System.out.println("Teste de indicadores: OK");
    }

    private static void testarFiltros(
            ServicoCatalogo catalogo) {

        ServicoFiltro filtro =
                new ServicoFiltro(catalogo);
        verificar(filtro.porAutor("Marina").tamanho() == 2, "Filtro por autor incorreto.");
        verificar(filtro.porCategoria("Literatura").tamanho() == 2, "Filtro por categoria incorreto.");
        verificar(filtro.porAutor("Inexistente").estaVazia(), "Autor inexistente encontrado.");

        for (Exemplar.Situacao situacao
                : Exemplar.Situacao.values()) {

            int esperado = 0;
            int encontrado = 0;

            for (Titulo titulo : catalogo.listar()) {
                esperado += titulo.contar(situacao);
            }

            for (Exemplar exemplar
                    : filtro.porSituacao(situacao)) {

                verificar(exemplar.getSituacao() == situacao,
                        "Exemplar com situação incorreta.");

                encontrado++;
            }

            verificar(encontrado == esperado,
                    "Quantidade incorreta para " + situacao);
        }

        for (Titulo titulo
                : filtro.porDisponibilidade(true)) {

            verificar(titulo.buscarExemplar(
                    Exemplar.Situacao.DISPONIVEL
            ).isPresent(), "Título sem exemplar disponível.");
        }

        for (Titulo titulo
                : filtro.porDisponibilidade(false)) {

            verificar(titulo.buscarExemplar(
                    Exemplar.Situacao.DISPONIVEL
            ).isEmpty(), "Título possui exemplar disponível.");
        }

        System.out.println("Teste de filtros: OK");
    }

    private static void verificar(
            boolean condicao, String mensagem) {

        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }
}