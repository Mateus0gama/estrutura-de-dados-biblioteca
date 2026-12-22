package biblioteca.interfaceconsole;

import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.servico.PoliticaBiblioteca;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoReserva;
import biblioteca.servico.ServicoUsuario;

import java.util.List;
import java.util.Optional;

/**
 * Submenu do módulo de reservas (RF13–RF17).
 */
public class MenuReservas implements Menu {

    private static final int OPCAO_VOLTAR = 0;
    private static final int OPCAO_MAXIMA = 7;

    private final Entrada entrada;
    private final ServicoReserva servicoReserva;
    private final ServicoCatalogo catalogo;
    private final Relogio relogio;

    public MenuReservas(
            Entrada entrada,
            ServicoReserva servicoReserva,
            ServicoCatalogo catalogo,
            Relogio relogio) {
        this.entrada = entrada;
        this.servicoReserva = servicoReserva;
        this.catalogo = catalogo;
        this.relogio = relogio;
    }

    public MenuReservas(
            Entrada entrada,
            ServicoCatalogo catalogo,
            ServicoUsuario servicoUsuario,
            PoliticaBiblioteca politica,
            Relogio relogio) {
        this(
                entrada,
                new ServicoReserva(catalogo, servicoUsuario, relogio),
                catalogo,
                relogio);
    }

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
        entrada.info("===== RESERVAS =====");
        entrada.info("1 - Criar reserva (RF13)");
        entrada.info("2 - Atender próxima reserva por devolução (RF14)");
        entrada.info("3 - Expirar reservas vencidas (RF15)");
        entrada.info("4 - Cancelar reserva (RF16)");
        entrada.info("5 - Consultar reservas de um usuário (RF17)");
        entrada.info("6 - Consultar posição na fila (RF17)");
        entrada.info("7 - Confirmar retirada de reserva atendida");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> criarReserva();
            case 2 -> atenderProximaReserva();
            case 3 -> expirarReservas();
            case 4 -> cancelarReserva();
            case 5 -> consultarReservasUsuario();
            case 6 -> consultarPosicaoFila();
            case 7 -> confirmarRetiradaReserva();
            default -> { /* 0: voltar */ }
        }
    }

    private void criarReserva() {
        entrada.info("--- Criar reserva ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código do título:");

        Reserva reserva = servicoReserva.reservar(matricula, isbn);
        entrada.info("Reserva registrada: " + reserva);
    }

    private void atenderProximaReserva() {
        entrada.info("--- Atender próxima reserva ---");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código do título devolvido:");
        String codigoPatrimonial = entrada.lerTextoObrigatorio("Código patrimonial do exemplar devolvido:");

        Exemplar exemplar = catalogo.obterExemplar(codigoPatrimonial);
        servicoReserva.atenderProximaReserva(isbn, exemplar);
        entrada.info("Atendimento processado para o exemplar " + exemplar.getCodigoPatrimonial() + ".");
    }

    private void expirarReservas() {
        entrada.info("--- Expirar reservas vencidas ---");
        String isbn = entrada.lerTextoOpcional("ISBN/código (vazio para todos):");

        int removidas = isbn.isEmpty()
                ? servicoReserva.expirarTodasReservasVencidas()
                : servicoReserva.expirarReservasVencidas(isbn);

        entrada.info("Reservas expiradas: " + removidas + " (data base: " + relogio.hoje() + ").");
    }

    private void cancelarReserva() {
        entrada.info("--- Cancelar reserva ---");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código do título:");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");

        boolean cancelada = servicoReserva.cancelarReserva(isbn, matricula);
        entrada.info(cancelada ? "Reserva cancelada." : "Nenhuma reserva pendente encontrada.");
    }

    private void consultarReservasUsuario() {
        entrada.info("--- Reservas do usuário ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");

        List<Reserva> reservas = servicoReserva.consultarReservasPorUsuario(matricula);
        if (reservas.isEmpty()) {
            entrada.info("Nenhuma reserva encontrada para a matrícula " + matricula + ".");
            return;
        }
        for (Reserva r : reservas) {
            entrada.info(r.toString());
        }
    }

    private void consultarPosicaoFila() {
        entrada.info("--- Posição na fila ---");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código do título:");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");

        int posicao = servicoReserva.posicaoNaFila(isbn, matricula);
        if (posicao == -1) {
            entrada.info("Usuário não está na fila pendente deste título.");
        } else {
            entrada.info("Posição na fila: " + posicao);
        }
    }

    private void confirmarRetiradaReserva() {
        entrada.info("--- Confirmar retirada de reserva atendida ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código do título:");

        Optional<Reserva> reserva = servicoReserva.obterAtendidaPara(matricula, isbn);
        if (reserva.isEmpty()) {
            entrada.info("Nenhuma reserva ATENDIDA encontrada para este usuário e título.");
            return;
        }

        servicoReserva.concluirRetirada(reserva.get());
        entrada.info("Retirada confirmada: " + reserva.get());
    }
}