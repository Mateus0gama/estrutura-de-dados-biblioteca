package biblioteca.testes;

import biblioteca.estruturas.Fila;
import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.modelo.Titulo;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoReserva;
import biblioteca.servico.ServicoUsuario;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Testes do módulo de reservas (RF13–RF17) e da fila FIFO encadeada {@code Fila<T>}.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesReserva}.</p>
 */
public class TestesReserva {

    private static int aprovados = 0;
    private static int reprovados = 0;

    public static void main(String[] args) {
        filaFifoBasicaEExcecoes();
        filaRemocaoIntermediariaEPosicao();
        filaInserirNaPosicao();
        usuarioBloqueadoNaoPodeReservar();
        usuarioInativoNaoPodeReservar();
        reservaBloqueadaComExemplarDisponivel();
        cancelamentoNoMeioEAtendimentoDaFila();
        expiracaoDeReservasVencidas();
        consultaDeReservasPorUsuario();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    private static void filaFifoBasicaEExcecoes() {
        Fila<String> fila = new Fila<>();
        verificar("Fila nova começa vazia", fila.estaVazia() && fila.tamanho() == 0);

        fila.enfileirar("A");
        fila.enfileirar("B");
        fila.enfileirar("C");
        verificar("Espiar mantém o primeiro sem remover", fila.espiar().equals("A") && fila.tamanho() == 3);
        verificar("Desenfileirar respeita ordem FIFO",
                fila.desenfileirar().equals("A")
                        && fila.desenfileirar().equals("B")
                        && fila.desenfileirar().equals("C")
                        && fila.estaVazia());

        boolean lancou = false;
        try {
            fila.desenfileirar();
        } catch (NoSuchElementException e) {
            lancou = true;
        }
        verificar("Desenfileirar fila vazia lança NoSuchElementException", lancou);
    }

    private static void filaRemocaoIntermediariaEPosicao() {
        Fila<String> fila = new Fila<>();
        fila.enfileirar("U1");
        fila.enfileirar("U2");
        fila.enfileirar("U3");
        fila.enfileirar("U4");

        verificar("Posições iniciais 1-based corretas",
                fila.posicaoDe("U1"::equals) == 1 && fila.posicaoDe("U3"::equals) == 3);
        verificar("Remoção no meio retorna true", fila.remover("U2"::equals));
        verificar("Ordem preservada após remoção intermediária",
                fila.posicaoDe("U1"::equals) == 1
                        && fila.posicaoDe("U2"::equals) == -1
                        && fila.posicaoDe("U3"::equals) == 2
                        && fila.posicaoDe("U4"::equals) == 3);
    }

    private static void filaInserirNaPosicao() {
        Fila<String> fila = new Fila<>();
        fila.enfileirar("U1");
        fila.enfileirar("U3");
        fila.inserirNaPosicao(2, "U2");

        verificar("Inserção na posição 2 coloca U2 entre U1 e U3",
                fila.desenfileirar().equals("U1")
                        && fila.desenfileirar().equals("U2")
                        && fila.desenfileirar().equals("U3"));
    }

    private static void usuarioBloqueadoNaoPodeReservar() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        ServicoCatalogo catalogo = criarCatalogoComTitulo(relogio, "9788535902778", 0);
        ServicoUsuario usuarios = new ServicoUsuario();
        usuarios.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        usuarios.bloquear("2024001");

        ServicoReserva servico = new ServicoReserva(catalogo, usuarios, relogio);
        esperarErro("Usuário bloqueado não pode reservar",
                () -> servico.reservar("2024001", "9788535902778"),
                "não pode realizar empréstimos");
    }

    private static void usuarioInativoNaoPodeReservar() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        ServicoCatalogo catalogo = criarCatalogoComTitulo(relogio, "9788535902778", 0);
        ServicoUsuario usuarios = new ServicoUsuario();
        usuarios.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        usuarios.inativar("2024001");

        ServicoReserva servico = new ServicoReserva(catalogo, usuarios, relogio);
        esperarErro("Usuário inativo não pode reservar",
                () -> servico.reservar("2024001", "9788535902778"),
                "não pode realizar empréstimos");
    }

    private static void reservaBloqueadaComExemplarDisponivel() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        ServicoCatalogo catalogo = criarCatalogoComTitulo(relogio, "9788535902778", 1);
        ServicoUsuario usuarios = new ServicoUsuario();
        usuarios.cadastrar("2024001", "Maria", "SI", "maria@teste.com");

        ServicoReserva servico = new ServicoReserva(catalogo, usuarios, relogio);
        esperarErro("Reserva é bloqueada quando há exemplar disponível",
                () -> servico.reservar("2024001", "9788535902778"),
                "exemplar disponível");

        Exemplar exemplar = catalogo.obterExemplar("PAT-01");
        verificar("Exemplar permanece DISPONIVEL para empréstimo direto",
                exemplar.getSituacao() == Exemplar.Situacao.DISPONIVEL);
    }

    private static void cancelamentoNoMeioEAtendimentoDaFila() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        ServicoCatalogo catalogo = criarCatalogoComTitulo(relogio, "9788535902778", 1);
        ServicoUsuario usuarios = new ServicoUsuario();
        usuarios.cadastrar("2024001", "Ana", "SI", "ana@teste.com");
        usuarios.cadastrar("2024002", "Bia", "SI", "bia@teste.com");
        usuarios.cadastrar("2024003", "Caio", "SI", "caio@teste.com");
        usuarios.cadastrar("2024004", "Dani", "SI", "dani@teste.com");

        // Com RF13 estrito, não há exemplar disponível para entrar na fila de reservas
        Exemplar exemplar = catalogo.obterExemplar("PAT-01");
        exemplar.setSituacao(Exemplar.Situacao.EMPRESTADO);

        ServicoReserva servico = new ServicoReserva(catalogo, usuarios, relogio);
        Reserva r1 = servico.reservar("2024001", "9788535902778");
        Reserva r2 = servico.reservar("2024002", "9788535902778");
        Reserva r3 = servico.reservar("2024003", "9788535902778");
        Reserva r4 = servico.reservar("2024004", "9788535902778");

        verificar("Posições antes do cancelamento: Ana=1, Bia=2, Caio=3, Dani=4",
                servico.posicaoNaFila("9788535902778", "2024001") == 1
                        && servico.posicaoNaFila("9788535902778", "2024002") == 2
                        && servico.posicaoNaFila("9788535902778", "2024003") == 3
                        && servico.posicaoNaFila("9788535902778", "2024004") == 4);

        boolean cancelou = servico.cancelarReserva("9788535902778", "2024003");
        verificar("Cancelar reserva no meio da fila retorna true e marca CANCELADA",
                cancelou && r3.getSituacao() == Reserva.Situacao.CANCELADA);
        verificar("Dani avança para posição 3 mantendo ordem",
                servico.posicaoNaFila("9788535902778", "2024001") == 1
                        && servico.posicaoNaFila("9788535902778", "2024002") == 2
                        && servico.posicaoNaFila("9788535902778", "2024003") == -1
                        && servico.posicaoNaFila("9788535902778", "2024004") == 3);

        exemplar.setSituacao(Exemplar.Situacao.DISPONIVEL);
        servico.atenderProximaReserva("9788535902778", exemplar);

        verificar("Próxima atendida é Ana (r1) e exemplar volta para RESERVADO",
                r1.getSituacao() == Reserva.Situacao.ATENDIDA
                        && r2.estaPendente()
                        && r4.estaPendente()
                        && exemplar.getSituacao() == Exemplar.Situacao.RESERVADO);
    }

    private static void expiracaoDeReservasVencidas() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        ServicoCatalogo catalogo = criarCatalogoComTitulo(relogio, "9788535902778", 0);
        ServicoUsuario usuarios = new ServicoUsuario();
        usuarios.cadastrar("2024001", "Maria", "SI", "maria@teste.com");

        ServicoReserva servico = new ServicoReserva(catalogo, usuarios, relogio);
        Reserva r1 = servico.reservar("2024001", "9788535902778");
        verificar("Reserva PENDENTE ainda não tem prazo de retirada",
            r1.getDataLimite() == null && r1.toString().contains("sem prazo de retirada"));

        // PENDENTE na fila (sem exemplar separado) não deve expirar
        relogio.definirHoje(LocalDate.of(2026, 12, 23));
        int expiradasPendente = servico.expirarReservasVencidas("9788535902778");
        verificar("Reserva PENDENTE não expira antes de ser atendida",
                expiradasPendente == 0
                        && r1.estaPendente()
                        && servico.posicaoNaFila("9788535902778", "2024001") == 1);

        // ATENDIDA (com exemplar separado) deve expirar após o prazo de retirada
        Exemplar exemplar = catalogo.cadastrarExemplar("9788535902778", "PAT-01", EstadoConservacao.BOM);
        servico.atenderProximaReserva("9788535902778", exemplar);
        verificar("Prazo de retirada começa quando a reserva é atendida",
            r1.getSituacao() == Reserva.Situacao.ATENDIDA
                && r1.getDataLimite().equals(LocalDate.of(2026, 12, 25)));

        relogio.avancarDias(2);
        int aindaNoPrazo = servico.expirarReservasVencidas("9788535902778");
        verificar("Reserva ATENDIDA continua válida até o último dia do prazo",
            aindaNoPrazo == 0
                && r1.getSituacao() == Reserva.Situacao.ATENDIDA
                && exemplar.getSituacao() == Exemplar.Situacao.RESERVADO);

        relogio.avancarDias(1);
        int expiradasAtendida = servico.expirarReservasVencidas("9788535902778");
        verificar("Reserva ATENDIDA vencida expira e libera o exemplar",
                expiradasAtendida == 1
                        && r1.getSituacao() == Reserva.Situacao.EXPIRADA
                        && exemplar.getSituacao() == Exemplar.Situacao.DISPONIVEL);
    }

    private static void consultaDeReservasPorUsuario() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        ServicoCatalogo catalogo = criarCatalogoComTitulo(relogio, "9788535902778", 0);
        ServicoUsuario usuarios = new ServicoUsuario();
        usuarios.cadastrar("2024001", "Maria", "SI", "maria@teste.com");

        ServicoReserva servico = new ServicoReserva(catalogo, usuarios, relogio);
        servico.reservar("2024001", "9788535902778");

        List<Reserva> lista = servico.consultarReservasPorUsuario("2024001");
        verificar("Consulta retorna reservas do usuário",
                lista.size() == 1 && lista.get(0).getMatricula().equals("2024001"));
    }

    // ------------------------------------------------------------ apoio

    private static ServicoCatalogo criarCatalogoComTitulo(Relogio relogio, String isbn, int qtdExemplares) {
        ServicoCatalogo catalogo = new ServicoCatalogo(relogio);
        DadosBibliograficos dados = new DadosBibliograficos(
                "Algoritmos", "", "Cormen", "Elsevier", 2012, "Computação", List.of("grafos"));
        Titulo titulo = catalogo.cadastrarTitulo(isbn, dados);
        for (int i = 1; i <= qtdExemplares; i++) {
            String codigo = String.format("PAT-%02d", i);
            catalogo.cadastrarExemplar(titulo.getIsbn(), codigo, EstadoConservacao.BOM);
        }
        return catalogo;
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

    private static void esperarErro(String descricao, Runnable acao, String trechoDaMensagem) {
        try {
            acao.run();
            reprovados++;
            System.out.println("[FALHA] " + descricao + " (nenhum erro foi lançado)");
        } catch (RegraNegocioException e) {
            verificar(descricao + " -> \"" + e.getMessage() + "\"",
                    e.getMessage().contains(trechoDaMensagem));
        }
    }
}