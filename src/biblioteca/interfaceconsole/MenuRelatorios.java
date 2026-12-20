package biblioteca.interfaceconsole;

import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Usuario;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoRelatorios;

import java.time.LocalDate;
import java.util.List;

/**
 * Submenu de relatórios (RF23 a RF26).
 */
public class MenuRelatorios implements Menu {

    private static final int OPCAO_VOLTAR = 0;
    private static final int OPCAO_MAXIMA = 4;
    private static final int LIMITE_RANKING = 10;

    private final Entrada entrada;
    private final ServicoRelatorios servico;

    public MenuRelatorios(Entrada entrada, ServicoRelatorios servico) {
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
        entrada.info("===== RELATÓRIOS =====");
        entrada.info("1 - Títulos mais emprestados em um período (RF23)");
        entrada.info("2 - Usuários com mais empréstimos em um período (RF25)");
        entrada.info("3 - Empréstimos em atraso e multas pendentes (RF24)");
        entrada.info("4 - Indicadores do acervo (RF26)");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> titulosMaisEmprestados();
            case 2 -> usuariosComMaisEmprestimos();
            case 3 -> atrasosEMultas();
            case 4 -> indicadores();
            default -> { /* 0: voltar */ }
        }
    }

    private void titulosMaisEmprestados() {
        LocalDate[] periodo = lerPeriodo();
        List<ServicoRelatorios.ItemRanking> ranking =
                servico.titulosMaisEmprestados(periodo[0], periodo[1], LIMITE_RANKING);
        imprimirRanking(ranking, "Nenhum empréstimo no período informado.");
    }

    private void usuariosComMaisEmprestimos() {
        LocalDate[] periodo = lerPeriodo();
        List<ServicoRelatorios.ItemRanking> ranking =
                servico.usuariosComMaisEmprestimos(periodo[0], periodo[1], LIMITE_RANKING);
        imprimirRanking(ranking, "Nenhum empréstimo no período informado.");
    }

    private void atrasosEMultas() {
        entrada.info("-- Empréstimos em atraso --");
        var atrasados = servico.emprestimosAtrasados();
        if (atrasados.isEmpty()) {
            entrada.info("Nenhum empréstimo em atraso.");
        }
        for (var e : atrasados) {
            entrada.info("Exemplar " + e.getPatrimonio() + " | usuário " + e.getMatricula()
                    + " | prevista " + e.getDataPrevista());
        }

        entrada.info("-- Multas pendentes --");
        List<Usuario> devedores = servico.usuariosComMultaPendente();
        if (devedores.isEmpty()) {
            entrada.info("Nenhuma multa pendente.");
        }
        for (Usuario u : devedores) {
            entrada.info(u.getNome() + " (" + u.getMatricula() + "): R$ "
                    + u.getMultaPendente().toPlainString().replace('.', ','));
        }
    }

    private void indicadores() {
        ServicoRelatorios.Indicadores ind = servico.indicadoresAcervo();
        entrada.info("Títulos cadastrados: " + ind.titulos());
        for (Exemplar.Situacao s : Exemplar.Situacao.values()) {
            entrada.info("  " + s.getDescricao() + ": " + ind.exemplaresPorSituacao().getOrDefault(s, 0));
        }
    }

    private LocalDate[] lerPeriodo() {
        LocalDate inicio = entrada.lerData("Início do período (dd/mm/aaaa):");
        LocalDate fim = entrada.lerData("Fim do período (dd/mm/aaaa):");
        return new LocalDate[] {inicio, fim};
    }

    private void imprimirRanking(List<ServicoRelatorios.ItemRanking> ranking, String mensagemVazia) {
        if (ranking.isEmpty()) {
            entrada.info(mensagemVazia);
            return;
        }
        int posicao = 1;
        for (ServicoRelatorios.ItemRanking item : ranking) {
            entrada.info(posicao + ". " + item.descricao() + " — " + item.quantidade() + " empréstimo(s)");
            posicao++;
        }
    }
}
