package biblioteca.interfaceconsole;

import biblioteca.modelo.Emprestimo;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoEmprestimo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Submenu de devoluções (RF10, RF11 e a listagem de atrasos de RF24).
 */
public class MenuDevolucoes implements Menu {

    private static final int OPCAO_VOLTAR = 0;
    private static final int OPCAO_MAXIMA = 2;

    private final Entrada entrada;
    private final ServicoEmprestimo servico;

    public MenuDevolucoes(Entrada entrada, ServicoEmprestimo servico) {
        this.entrada = entrada;
        this.servico = servico;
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
        entrada.info("===== DEVOLUÇÕES =====");
        entrada.info("1 - Registrar devolução (RF10, RF11)");
        entrada.info("2 - Listar empréstimos em atraso (RF24)");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> devolver();
            case 2 -> listarAtrasados();
            default -> { /* 0: voltar */ }
        }
    }

    private void devolver() {
        entrada.info("--- Registrar devolução ---");
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial do exemplar devolvido:");

        BigDecimal multa = servico.devolver(codigo);
        if (multa.signum() > 0) {
            entrada.info("Devolução registrada com atraso. Multa simulada: R$ "
                    + multa.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + ".");
        } else {
            entrada.info("Devolução registrada no prazo.");
        }
    }

    private void listarAtrasados() {
        entrada.info("--- Empréstimos em atraso ---");
        List<Emprestimo> atrasados = servico.emprestimosAtrasados();
        if (atrasados.isEmpty()) {
            entrada.info("Nenhum empréstimo em atraso.");
            return;
        }
        for (Emprestimo e : atrasados) {
            entrada.info("Exemplar " + e.getPatrimonio() + " | usuário " + e.getMatricula()
                    + " | prevista " + Entrada.FORMATO_DATA.format(e.getDataPrevista()));
        }
    }
}
