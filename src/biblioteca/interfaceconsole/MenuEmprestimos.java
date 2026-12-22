package biblioteca.interfaceconsole;

import biblioteca.modelo.Emprestimo;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoEmprestimo;

import java.util.List;

/**
 * Submenu de empréstimos (RF08, RF09, RF12, RF14 e RF18).
 */
public class MenuEmprestimos implements Menu {

    private static final int OPCAO_VOLTAR = 0;
    private static final int OPCAO_MAXIMA = 4;

    private final Entrada entrada;
    private final ServicoEmprestimo servico;

    public MenuEmprestimos(Entrada entrada, ServicoEmprestimo servico) {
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
        entrada.info("===== EMPRÉSTIMOS =====");
        entrada.info("1 - Emprestar exemplar (RF08, RF09)");
        entrada.info("2 - Renovar empréstimo (RF12)");
        entrada.info("3 - Retirar exemplar reservado (RF14)");
        entrada.info("4 - Consultar empréstimos de um usuário (RF18)");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> emprestar();
            case 2 -> renovar();
            case 3 -> retirarReserva();
            case 4 -> consultar();
            default -> { /* 0: voltar */ }
        }
    }

    private void emprestar() {
        entrada.info("--- Emprestar exemplar ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial do exemplar:");

        Emprestimo e = servico.emprestar(matricula, codigo);
        entrada.info("Empréstimo registrado. Devolver até " + Entrada.FORMATO_DATA.format(e.getDataPrevista()) + ".");
    }

    private void renovar() {
        entrada.info("--- Renovar empréstimo ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial do exemplar:");

        Emprestimo e = servico.renovar(matricula, codigo);
        entrada.info("Renovação registrada (" + e.getRenovacoes() + "/"
            + ServicoEmprestimo.MAX_RENOVACOES + "). Nova data prevista: "
            + Entrada.FORMATO_DATA.format(e.getDataPrevista()) + ".");
    }

    private void retirarReserva() {
        entrada.info("--- Retirar exemplar reservado ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");
        String isbn = entrada.lerTextoObrigatorio("ISBN/código do título reservado:");

        Emprestimo e = servico.retirarReserva(matricula, isbn);
        entrada.info("Reserva retirada. Exemplar " + e.getPatrimonio()
                + ", devolver até " + Entrada.FORMATO_DATA.format(e.getDataPrevista()) + ".");
    }

    private void consultar() {
        entrada.info("--- Empréstimos do usuário ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula do usuário:");

        List<Emprestimo> historico = servico.historicoDoUsuario(matricula);
        if (historico.isEmpty()) {
            entrada.info("Nenhum empréstimo encontrado para a matrícula " + matricula + ".");
            return;
        }
        for (Emprestimo e : historico) {
            entrada.info(situacaoDoEmprestimo(e) + " | exemplar " + e.getPatrimonio()
                    + " | ISBN " + e.getIsbn()
                    + " | retirada " + Entrada.FORMATO_DATA.format(e.getDataEmprestimo())
                    + " | prevista " + Entrada.FORMATO_DATA.format(e.getDataPrevista())
                    + (e.getDataDevolucao() == null ? "" : " | devolvido em " + Entrada.FORMATO_DATA.format(e.getDataDevolucao()))
                    + " | renovações " + e.getRenovacoes());
        }
    }

    private String situacaoDoEmprestimo(Emprestimo e) {
        if (!e.estaAtivo()) {
            return "[DEVOLVIDO]";
        }
        return servico.estaAtrasado(e) ? "[ATRASADO]" : "[ATIVO]";
    }
}