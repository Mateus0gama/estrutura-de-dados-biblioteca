package biblioteca.interfaceconsole;

/**
 * Menu provisório de um módulo que ainda não foi integrado ao sistema.
 *
 * <p>Ocupa o lugar do menu real no {@link MenuPrincipal} até o responsável
 * pelo módulo registrar o seu. Apenas informa que o módulo está em
 * desenvolvimento e volta.</p>
 */
public class MenuEmDesenvolvimento implements Menu {

    private final String nomeDoModulo;
    private final Entrada entrada;

    /**
     * Cria o menu provisório.
     *
     * @param nomeDoModulo nome exibido na mensagem (por exemplo, "Reservas")
     * @param entrada      saída do console
     */
    public MenuEmDesenvolvimento(String nomeDoModulo, Entrada entrada) {
        this.nomeDoModulo = nomeDoModulo;
        this.entrada = entrada;
    }

    @Override
    public void executar() {
        entrada.info("O módulo \"" + nomeDoModulo + "\" ainda está em desenvolvimento.");
    }
}
