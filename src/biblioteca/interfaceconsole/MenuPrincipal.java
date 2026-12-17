package biblioteca.interfaceconsole;

import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;

/**
 * Menu principal do sistema (RF28): leva aos submenus de cada módulo.
 *
 * <p>Numeração, igual à usada no roteiro de demonstração do README:</p>
 * <pre>
 * 1 Catálogo      2 Usuários     3 Empréstimos   4 Devoluções
 * 5 Reservas      6 Multas       7 Relatórios    8 Administração
 * 0 Sair
 * </pre>
 *
 * <p><b>Decisão de implementação:</b> cada posição começa com um
 * {@link MenuEmDesenvolvimento}. Quando um módulo fica pronto, o seu
 * responsável chama {@link #registrar(int, Menu)} no {@code Main} com o menu
 * real. Assim cada pessoa altera apenas uma linha, o que evita conflitos no
 * Git e permite integrar os módulos em qualquer ordem.</p>
 */
public class MenuPrincipal implements Menu {

    /** Títulos das opções 1 a 8, na ordem do menu. */
    private static final String[] TITULOS = {
            "Catálogo", "Usuários", "Empréstimos", "Devoluções",
            "Reservas", "Multas", "Relatórios", "Administração"
    };

    private final Entrada entrada;
    private final Relogio relogio;
    private final Menu[] submenus = new Menu[TITULOS.length];

    /**
     * Cria o menu principal com todos os módulos ainda "em desenvolvimento".
     *
     * @param entrada leitura e escrita no console
     * @param relogio relógio do sistema, usado para mostrar a data no cabeçalho
     */
    public MenuPrincipal(Entrada entrada, Relogio relogio) {
        this.entrada = entrada;
        this.relogio = relogio;
        for (int i = 0; i < TITULOS.length; i++) {
            submenus[i] = new MenuEmDesenvolvimento(TITULOS[i], entrada);
        }
    }

    /**
     * Liga o menu real de um módulo a uma opção do menu principal.
     *
     * @param numero número da opção (1 a 8)
     * @param menu   menu do módulo; não pode ser nulo
     * @throws IllegalArgumentException se o número estiver fora de 1 a 8 ou se
     *                                  o menu for nulo (erro de programação)
     */
    public void registrar(int numero, Menu menu) {
        if (numero < 1 || numero > TITULOS.length) {
            throw new IllegalArgumentException("Opção de menu inexistente: " + numero);
        }
        if (menu == null) {
            throw new IllegalArgumentException("O menu não pode ser nulo.");
        }
        submenus[numero - 1] = menu;
    }

    /**
     * Executa o menu principal até o usuário escolher sair (opção 0).
     *
     * <p>Qualquer {@link RegraNegocioException} que escape de um submenu é
     * capturada aqui, como rede de segurança: o erro é mostrado e o sistema
     * continua funcionando.</p>
     *
     * @throws IllegalStateException se a entrada do console for encerrada
     */
    @Override
    public void executar() {
        int opcao;
        do {
            exibirOpcoes();
            opcao = entrada.lerInteiro("Escolha uma opção:", 0, TITULOS.length);
            if (opcao != 0) {
                try {
                    submenus[opcao - 1].executar();
                } catch (RegraNegocioException e) {
                    entrada.erro(e.getMessage());
                }
            }
        } while (opcao != 0);
        entrada.info("Sistema encerrado. Até logo!");
    }

    private void exibirOpcoes() {
        entrada.info("");
        entrada.info("===== BIBLIOTECA UNIVERSITÁRIA =====");
        entrada.info("Data do sistema: " + relogio.hoje().format(Entrada.FORMATO_DATA));
        for (int i = 0; i < TITULOS.length; i++) {
            entrada.info((i + 1) + " - " + TITULOS[i]);
        }
        entrada.info("0 - Sair");
    }
}
