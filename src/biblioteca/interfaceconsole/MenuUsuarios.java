package biblioteca.interfaceconsole;

import biblioteca.modelo.Usuario;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoUsuario;

import java.util.List;

/**
 * Submenu de usuários do console (RF03, RF04 e parte do RF28).
 *
 * <p>Esta classe só cuida da <b>interação</b>: pergunta os dados, chama o
 * {@link ServicoUsuario} e mostra o resultado. Nenhuma regra de negócio fica
 * aqui. Quando o serviço recusa uma operação (por exemplo, matrícula
 * duplicada), a {@link RegraNegocioException} é capturada, a mensagem é
 * exibida e o menu continua funcionando.</p>
 *
 * <p>Numeração das opções: 1 e 2 (cadastrar e editar) seguem o mapeamento de
 * requisitos do README do grupo; 0 volta ao menu anterior.</p>
 */
public class MenuUsuarios implements Menu {

    private static final int OPCAO_VOLTAR = 0;
    private static final int OPCAO_MAXIMA = 6;

    private final Entrada entrada;
    private final ServicoUsuario servico;

    /**
     * Cria o submenu.
     *
     * @param entrada leitura e escrita no console
     * @param servico serviço que guarda e valida os usuários
     */
    public MenuUsuarios(Entrada entrada, ServicoUsuario servico) {
        this.entrada = entrada;
        this.servico = servico;
    }

    /**
     * Executa o submenu até o usuário escolher voltar (opção 0).
     *
     * @throws IllegalStateException se a entrada do console for encerrada
     */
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
        entrada.info("===== USUÁRIOS =====");
        entrada.info("1 - Cadastrar usuário");
        entrada.info("2 - Editar dados de usuário");
        entrada.info("3 - Buscar usuário por matrícula");
        entrada.info("4 - Listar usuários");
        entrada.info("5 - Ativar ou inativar usuário");
        entrada.info("6 - Bloquear ou desbloquear usuário");
        entrada.info("0 - Voltar");
    }

    private void tratar(int opcao) {
        switch (opcao) {
            case 1 -> cadastrar();
            case 2 -> editar();
            case 3 -> buscar();
            case 4 -> listar();
            case 5 -> alterarSituacao();
            case 6 -> alterarBloqueio();
            default -> { /* 0: apenas volta */ }
        }
    }

    // --------------------------------------------------------------- ações

    private void cadastrar() {
        entrada.info("--- Cadastrar usuário ---");
        String matricula = entrada.lerTextoObrigatorio("Matrícula:");
        String nome = entrada.lerTextoObrigatorio("Nome:");
        String cursoSetor = entrada.lerTextoObrigatorio("Curso/Setor:");
        String contato = entrada.lerTextoObrigatorio("Contato (fictício):");

        Usuario criado = servico.cadastrar(matricula, nome, cursoSetor, contato);
        entrada.info("Usuário cadastrado com sucesso:");
        exibirDetalhe(criado);
    }

    private void editar() {
        entrada.info("--- Editar usuário ---");
        Usuario atual = servico.obterPorMatricula(entrada.lerTextoObrigatorio("Matrícula:"));
        exibirDetalhe(atual);
        entrada.info("Digite o novo valor ou apenas ENTER para manter o atual. A matrícula não pode ser alterada.");

        String nome = entrada.lerTextoOpcional("Nome [" + atual.getNome() + "]:");
        String cursoSetor = entrada.lerTextoOpcional("Curso/Setor [" + atual.getCursoSetor() + "]:");
        String contato = entrada.lerTextoOpcional("Contato [" + atual.getContato() + "]:");

        if (nome.isEmpty() && cursoSetor.isEmpty() && contato.isEmpty()) {
            entrada.info("Nenhum dado foi alterado.");
            return;
        }
        Usuario editado = servico.editar(
                atual.getMatricula(),
                nome.isEmpty() ? atual.getNome() : nome,
                cursoSetor.isEmpty() ? atual.getCursoSetor() : cursoSetor,
                contato.isEmpty() ? atual.getContato() : contato);
        entrada.info("Dados atualizados com sucesso:");
        exibirDetalhe(editado);
    }

    private void buscar() {
        entrada.info("--- Buscar usuário ---");
        exibirDetalhe(servico.obterPorMatricula(entrada.lerTextoObrigatorio("Matrícula:")));
    }

    private void listar() {
        List<Usuario> todos = servico.listar();
        if (todos.isEmpty()) {
            entrada.info("Nenhum usuário cadastrado.");
            return;
        }
        entrada.info("--- Usuários cadastrados ---");
        entrada.info(String.format("%-12s %-25s %-25s %-8s %s",
                "MATRÍCULA", "NOME", "CURSO/SETOR", "SITUAÇÃO", "BLOQUEIO"));
        for (Usuario u : todos) {
            entrada.info(String.format("%-12s %-25s %-25s %-8s %s",
                    cortar(u.getMatricula(), 12),
                    cortar(u.getNome(), 25),
                    cortar(u.getCursoSetor(), 25),
                    u.getSituacao().getDescricao(),
                    u.isBloqueado() ? "Bloqueado" : "-"));
        }
        entrada.info("Total: " + todos.size() + " usuário(s).");
    }

    private void alterarSituacao() {
        entrada.info("--- Ativar ou inativar usuário ---");
        Usuario u = servico.obterPorMatricula(entrada.lerTextoObrigatorio("Matrícula:"));
        entrada.info("Situação atual: " + u.getSituacao().getDescricao());
        int escolha = entrada.lerInteiro("1 - Ativar | 2 - Inativar | 0 - Cancelar:", 0, 2);
        if (escolha == 1) {
            servico.ativar(u.getMatricula());
            entrada.info("Usuário ativado.");
        } else if (escolha == 2) {
            servico.inativar(u.getMatricula());
            entrada.info("Usuário inativado. O histórico foi preservado.");
        }
    }

    private void alterarBloqueio() {
        entrada.info("--- Bloquear ou desbloquear usuário ---");
        Usuario u = servico.obterPorMatricula(entrada.lerTextoObrigatorio("Matrícula:"));
        entrada.info("Bloqueio atual: " + (u.isBloqueado() ? "Bloqueado" : "Sem bloqueio"));
        int escolha = entrada.lerInteiro("1 - Bloquear | 2 - Desbloquear | 0 - Cancelar:", 0, 2);
        if (escolha == 1) {
            servico.bloquear(u.getMatricula());
            entrada.info("Usuário bloqueado.");
        } else if (escolha == 2) {
            servico.desbloquear(u.getMatricula());
            entrada.info("Bloqueio removido.");
        }
    }

    // --------------------------------------------------------------- apoio

    private void exibirDetalhe(Usuario u) {
        entrada.info("  Matrícula   : " + u.getMatricula());
        entrada.info("  Nome        : " + u.getNome());
        entrada.info("  Curso/Setor : " + u.getCursoSetor());
        entrada.info("  Contato     : " + u.getContato());
        entrada.info("  Situação    : " + u.getSituacao().getDescricao());
        entrada.info("  Bloqueio    : " + (u.isBloqueado() ? "Sim" : "Não"));
    }

    /** Corta textos longos para não desalinhar a tabela da listagem. */
    private static String cortar(String texto, int limite) {
        return texto.length() <= limite ? texto : texto.substring(0, limite - 1) + "…";
    }
}
