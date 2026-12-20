package biblioteca.interfaceconsole;

import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoEmprestimo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Submenu de multas (RF11): consulta da dívida e quitação simulada.
 */
public class MenuMultas implements Menu {

    private static final int OPCAO_VOLTAR = 0;
    private static final int OPCAO_MAXIMA = 2;

    private final Entrada entrada;
    private final ServicoEmprestimo servico;

    public MenuMultas(Entrada entrada, ServicoEmprestimo servico) {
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
        entrada.info("===== MULTAS =====");
        entrada.info("1 - Consultar multa pendente de um usuário");
        entrada.info("2 - Quitar multa (pagamento simulado)");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> consultar();
            case 2 -> quitar();
            default -> { /* 0: voltar */ }
        }
    }

    private void consultar() {
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        BigDecimal valor = servico.consultarMulta(matricula);
        entrada.info("Multa pendente de " + matricula + ": R$ "
                + valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ','));
    }

    private void quitar() {
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        servico.quitarMulta(matricula);
        entrada.info("Multa quitada (pagamento simulado) para " + matricula + ".");
    }
}
