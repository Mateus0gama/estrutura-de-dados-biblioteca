package biblioteca.testes;

import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Emprestimo;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.modelo.Titulo;
import biblioteca.servico.PoliticaBiblioteca;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoEmprestimo;
import biblioteca.servico.ServicoHistorico;
import biblioteca.servico.ServicoRelatorios;
import biblioteca.servico.ServicoReserva;
import biblioteca.servico.ServicoUsuario;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Testes das conexões do módulo de empréstimos: emprestar, retirar reserva, renovar, devolver com multa,
 * expiração de reservas atendidas, cancelamento e relatórios.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesEmprestimo}.</p>
 */
public class TestesEmprestimo {

    private static final String ISBN = "9788535902778";
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 20);

    private static int aprovados = 0;
    private static int reprovados = 0;

    /** Conjunto de serviços ligados como no {@code Main}. */
    private record Sistema(Relogio relogio, ServicoCatalogo catalogo, ServicoUsuario usuarios,
                           ServicoHistorico historico, ServicoReserva reservas, ServicoEmprestimo emprestimos) { }

    public static void main(String[] args) {
        emprestarMudaSituacaoERegistraNoHistorico();
        emprestarRecusaExemplarIndisponivelOuSeparadoParaReserva();
        limiteDeEmprestimosSimultaneos();
        devolucaoAtrasadaCobraMultaEBloqueiaAteQuitar();
        devolucaoPassaExemplarAoProximoDaFilaERetiradaFunciona();
        reservaAtendidaExpiraEExemplarVaiParaOProximo();
        cancelarReservaAtendidaLiberaExemplar();
        renovacaoRespeitaLimiteEReservaPendente();
        usuarioComMultaNaoReserva();
        relatorioDeTitulosMaisEmprestados();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    private static void emprestarMudaSituacaoERegistraNoHistorico() {
        Sistema s = criar(1, politicaPadrao());
        int antes = s.historico().quantidade();

        Emprestimo e = s.emprestimos().emprestar("2024001", "PAT-01");

        Exemplar exemplar = s.catalogo().obterExemplar("PAT-01");
        verificar("Empréstimo nasce ativo, com prazo de 14 dias",
                e.estaAtivo() && e.getDataPrevista().equals(HOJE.plusDays(14)));
        verificar("Exemplar passa para EMPRESTADO", exemplar.getSituacao() == Exemplar.Situacao.EMPRESTADO);
        verificar("Operação entra no histórico", s.historico().quantidade() == antes + 1);
        verificar("Empréstimo fica registrado na lista de movimentações",
                s.emprestimos().historicoDoUsuario("2024001").size() == 1);
    }

    private static void emprestarRecusaExemplarIndisponivelOuSeparadoParaReserva() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        verificarErro("Exemplar já emprestado é recusado",
                () -> s.emprestimos().emprestar("2024002", "PAT-01"), "não está disponível");

        Sistema t = criar(1, politicaPadrao());
        t.emprestimos().emprestar("2024001", "PAT-01");
        t.reservas().reservar("2024002", ISBN);
        t.emprestimos().devolver("PAT-01");
        verificarErro("Exemplar separado para reserva não pode ser emprestado a outro",
                () -> t.emprestimos().emprestar("2024003", "PAT-01"), "separado para outra reserva");
    }

    private static void limiteDeEmprestimosSimultaneos() {
        Sistema s = criar(2, new PoliticaBiblioteca(1, 1.50, 14, 7, 2));
        s.emprestimos().emprestar("2024001", "PAT-01");
        verificarErro("Limite de 1 empréstimo impede o segundo",
                () -> s.emprestimos().emprestar("2024001", "PAT-02"), "Limite de 1");
    }

    private static void devolucaoAtrasadaCobraMultaEBloqueiaAteQuitar() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        s.relogio().avancarDias(16);

        BigDecimal multa = s.emprestimos().devolver("PAT-01");
        verificar("Devolução 2 dias atrasada cobra R$ 3,00 (2 × R$ 1,50)",
                multa.compareTo(new BigDecimal("3.00")) == 0);
        verificar("Multa é somada à dívida do usuário",
                s.emprestimos().consultarMulta("2024001").compareTo(new BigDecimal("3.00")) == 0);
        verificarErro("Usuário com multa pendente não empresta",
                () -> s.emprestimos().emprestar("2024001", "PAT-01"), "multa pendente");

        s.emprestimos().quitarMulta("2024001");
        Emprestimo novo = s.emprestimos().emprestar("2024001", "PAT-01");
        verificar("Após quitar a multa, o empréstimo volta a ser permitido", novo.estaAtivo());
        verificarErro("Quitar sem multa pendente é recusado",
                () -> s.emprestimos().quitarMulta("2024002"), "não possui multa pendente");
    }

    private static void devolucaoPassaExemplarAoProximoDaFilaERetiradaFunciona() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        Reserva reserva = s.reservas().reservar("2024002", "978-8535902778");
        verificar("Reserva guarda o ISBN canônico do título",
                reserva.getIsbn().equals(ISBN));

        s.emprestimos().devolver("PAT-01");
        verificar("Devolução encontra a fila mesmo quando o ISBN foi digitado com hífen",
                reserva.getSituacao() == Reserva.Situacao.ATENDIDA
                        && s.catalogo().obterExemplar("PAT-01").getSituacao() == Exemplar.Situacao.RESERVADO);

        Emprestimo retirado = s.emprestimos().retirarReserva("2024002", ISBN);
        verificar("Retirada da reserva vira empréstimo do exemplar separado",
                retirado.getPatrimonio().equals("PAT-01")
                        && s.catalogo().obterExemplar("PAT-01").getSituacao() == Exemplar.Situacao.EMPRESTADO);
        verificarErro("Retirada não se repete",
                () -> s.emprestimos().retirarReserva("2024002", ISBN), "Não há exemplar reservado");
    }

    private static void reservaAtendidaExpiraEExemplarVaiParaOProximo() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        Reserva primeira = s.reservas().reservar("2024002", ISBN);
        s.emprestimos().devolver("PAT-01");
        s.relogio().avancarDias(1);
        s.reservas().reservar("2024003", ISBN);

        s.relogio().definirHoje(HOJE.plusDays(3));
        s.reservas().expirarTodasReservasVencidas();

        verificar("Reserva ATENDIDA expira depois dos dois dias de retirada",
                primeira.getSituacao() == Reserva.Situacao.EXPIRADA);
        verificar("Exemplar vai para o próximo da fila",
                s.catalogo().obterExemplar("PAT-01").getSituacao() == Exemplar.Situacao.RESERVADO
                        && s.reservas().consultarReservasPorUsuario("2024003").get(0).getSituacao()
                                == Reserva.Situacao.ATENDIDA);
        verificar("Reserva que aguardou na fila recebe dois dias novos ao ser atendida",
                s.reservas().consultarReservasPorUsuario("2024003").get(0).getDataLimite()
                        .equals(HOJE.plusDays(5)));

        s.relogio().definirHoje(HOJE.plusDays(5));
        s.reservas().expirarTodasReservasVencidas();
        verificar("O terceiro consegue retirar",
                s.emprestimos().retirarReserva("2024003", ISBN).getMatricula().equals("2024003"));
    }

    private static void cancelarReservaAtendidaLiberaExemplar() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        s.reservas().reservar("2024002", ISBN);
        s.emprestimos().devolver("PAT-01");

        boolean cancelou = s.reservas().cancelarReserva(ISBN, "2024002");
        verificar("Cancelar reserva já atendida é aceito", cancelou);
        verificar("Exemplar cancelado volta a ficar disponível",
                s.catalogo().obterExemplar("PAT-01").getSituacao() == Exemplar.Situacao.DISPONIVEL);
    }

    private static void renovacaoRespeitaLimiteEReservaPendente() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        Emprestimo renovado = s.emprestimos().renovar("2024001", "PAT-01");
        verificar("Primeira renovação soma 7 dias ao prazo",
                renovado.getDataPrevista().equals(HOJE.plusDays(21)) && renovado.getRenovacoes() == 1);
        verificarErro("Segunda renovação é recusada pelo limite de 1",
                () -> s.emprestimos().renovar("2024001", "PAT01"), "Limite de 1");

        Sistema t = criar(1, politicaPadrao());
        t.emprestimos().emprestar("2024001", "PAT-01");
        t.reservas().reservar("2024002", ISBN);
        verificarErro("Renovação negada quando há reserva pendente para o título",
                () -> t.emprestimos().renovar("2024001", "PAT-01"), "reserva pendente");
    }

    private static void usuarioComMultaNaoReserva() {
        Sistema s = criar(1, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        s.relogio().avancarDias(16);
        s.emprestimos().devolver("PAT-01");

        verificarErro("Usuário com multa não consegue reservar",
                () -> s.reservas().reservar("2024001", ISBN), "não pode realizar empréstimos");
    }

    private static void relatorioDeTitulosMaisEmprestados() {
        Sistema s = criar(2, politicaPadrao());
        s.emprestimos().emprestar("2024001", "PAT-01");
        s.emprestimos().emprestar("2024002", "PAT-02");

        ServicoRelatorios relatorios = new ServicoRelatorios(s.catalogo(), s.usuarios(), s.emprestimos());
        List<ServicoRelatorios.ItemRanking> ranking = relatorios.titulosMaisEmprestados(
                HOJE, HOJE, 5);
        verificar("Ranking conta os dois empréstimos do título",
                ranking.size() == 1 && ranking.get(0).quantidade() == 2);
        verificar("Consulta de atrasos começa vazia",
                relatorios.emprestimosAtrasados().isEmpty());
    }

    // ------------------------------------------------------------------ infraestrutura

    private static PoliticaBiblioteca politicaPadrao() {
        return PoliticaBiblioteca.padrao();
    }

    /** Cria um sistema com um título de {@code exemplares} cópias (PAT-01, PAT-02...) e dois usuários. */
    private static Sistema criar(int exemplares, PoliticaBiblioteca politica) {
        Relogio relogio = new Relogio(HOJE);
        ServicoCatalogo catalogo = new ServicoCatalogo(relogio);
        ServicoUsuario usuarios = new ServicoUsuario();
        ServicoHistorico historico = new ServicoHistorico(relogio);

        DadosBibliograficos dados = new DadosBibliograficos(
                "Algoritmos", "", "Cormen", "Elsevier", 2012, "Computação", List.of("grafos"));
        Titulo titulo = catalogo.cadastrarTitulo(ISBN, dados);
        for (int i = 1; i <= exemplares; i++) {
            catalogo.cadastrarExemplar(titulo.getIsbn(), String.format("PAT-%02d", i), EstadoConservacao.BOM);
        }
        for (String matricula : List.of("2024001", "2024002", "2024003")) {
            usuarios.cadastrar(matricula, "Usuário " + matricula, "SI", matricula + "@teste.com");
        }

        ServicoReserva reservas = new ServicoReserva(catalogo, usuarios, relogio);
        ServicoEmprestimo emprestimos = new ServicoEmprestimo(
                catalogo, usuarios, reservas, historico, relogio, politica);
        return new Sistema(relogio, catalogo, usuarios, historico, reservas, emprestimos);
    }

    private static void verificar(String descricao, boolean condicao) {
        if (condicao) {
            aprovados++;
            System.out.println("[OK]    " + descricao);
        } else {
            reprovados++;
            System.out.println("[FALHA] " + descricao);
        }
    }

    private static void verificarErro(String descricao, Runnable acao, String trechoEsperado) {
        try {
            acao.run();
            reprovados++;
            System.out.println("[FALHA] " + descricao + " (a operação deveria ser recusada)");
        } catch (RegraNegocioException e) {
            boolean ok = e.getMessage().contains(trechoEsperado);
            if (ok) {
                aprovados++;
            } else {
                reprovados++;
            }
            System.out.println((ok ? "[OK]    " : "[FALHA] ") + descricao
                    + (ok ? "" : " -> mensagem: " + e.getMessage()));
        }
    }
}