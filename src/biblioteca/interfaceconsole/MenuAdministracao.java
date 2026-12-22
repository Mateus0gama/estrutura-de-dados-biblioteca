package biblioteca.interfaceconsole;

import biblioteca.modelo.Operacao;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoAdministracao;
import biblioteca.servico.ServicoHistorico;

/** Submenu de administração: histórico, desfazer, data simulada e exemplares. */
public class MenuAdministracao implements Menu {
    private final Entrada entrada;
    private final ServicoAdministracao administracao;
    private final ServicoHistorico historico;
    private final Relogio relogio;

    public MenuAdministracao(Entrada entrada, ServicoAdministracao administracao,
                             ServicoHistorico historico, Relogio relogio) {
        this.entrada = entrada;
        this.administracao = administracao;
        this.historico = historico;
        this.relogio = relogio;
    }

    @Override
    public void executar() {
        int opcao;
        do {
            entrada.info("");
            entrada.info("===== ADMINISTRAÇÃO =====");
            entrada.info("1 - Exibir histórico de operações");
            entrada.info("2 - Desfazer última operação");
            entrada.info("3 - Avançar dias (data simulada)");
            entrada.info("4 - Alterar situação de exemplar");
            entrada.info("5 - Registrar baixa de exemplar");
            entrada.info("6 - Consultar exemplar");
            entrada.info("0 - Voltar");

            opcao = entrada.lerInteiro("Escolha uma opção:", 0, 6);
            try {
                switch (opcao) {
                    case 1 -> exibirHistorico();
                    case 2 -> desfazer();
                    case 3 -> avancarDias();
                    case 4 -> alterarSituacaoExemplar();
                    case 5 -> baixarExemplar();
                    case 6 -> consultarExemplar();
                    default -> { }
                }
            } catch (RegraNegocioException e) {
                entrada.erro(e.getMessage());
            }
        } while (opcao != 0);
    }

    private void exibirHistorico() {
        if (historico.quantidade() == 0) {
            entrada.info("Nenhuma operação registrada.");
            return;
        }
        entrada.info("--- Histórico (mais recente primeiro) ---");
        for (Operacao operacao : historico.listarHistorico()) {
            entrada.info(operacao.toString());
        }
    }

    private void desfazer() {
        if (!historico.temOperacaoReversivel()) {
            entrada.info("Não há operação para desfazer.");
            return;
        }
        if (entrada.confirmar("Desfazer a última operação reversível?")) {
            entrada.info(historico.desfazerUltimaOperacao().toString());
        }
    }

    private void avancarDias() {
        int dias = entrada.lerInteiro("Quantos dias avançar?", 1, 3650);
        relogio.avancarDias(dias);
        entrada.info("Data do sistema: " + relogio.hoje().format(Entrada.FORMATO_DATA));
    }

    public void alterarSituacaoExemplar() {
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial:");
        entrada.info("Situação atual: " + administracao.consultarExemplar(codigo));
        entrada.info("1 - Perdido");
        entrada.info("2 - Danificado");
        entrada.info("3 - Em manutenção");
        entrada.info("4 - Voltar ao acervo (disponível)");
        entrada.info("0 - Cancelar");
        switch (entrada.lerInteiro("Nova situação:", 0, 4)) {
            case 1 -> administracao.registrarPerda(codigo);
            case 2 -> administracao.registrarDano(codigo);
            case 3 -> administracao.registrarManutencao(codigo);
            case 4 -> administracao.registrarRetornoAoAcervo(codigo);
            default -> {
                entrada.info("Nada foi alterado.");
                return;
            }
        }
        entrada.info("Situação atualizada: " + administracao.consultarExemplar(codigo));
    }

    public void baixarExemplar() {
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial:");
        entrada.info(administracao.consultarExemplar(codigo).toString());
        if (entrada.confirmar("Confirmar a baixa? Ela não pode ser desfeita.")) {
            administracao.registrarBaixa(codigo);
            entrada.info("Baixa registrada. O exemplar continua no histórico.");
        } else {
            entrada.info("Nenhuma baixa foi registrada.");
        }
    }

    public void consultarExemplar() {
        String codigo = entrada.lerTextoObrigatorio("Código patrimonial:");
        entrada.info(administracao.identificarExemplar(codigo).toString());
        entrada.info(administracao.consultarExemplar(codigo).toString());
    }
}
