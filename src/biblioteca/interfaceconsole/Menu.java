package biblioteca.interfaceconsole;

/**
 * Contrato de qualquer menu do sistema (submenu de módulo ou menu principal).
 *
 * <p>Cada integrante do grupo implementa esta interface no menu do seu módulo
 * (por exemplo, {@code MenuReservas}) e o registra no {@link MenuPrincipal}.
 * Assim o menu principal não precisa conhecer os detalhes de nenhum módulo.</p>
 */
public interface Menu {

    /**
     * Exibe o menu e interage com o usuário até ele escolher voltar.
     *
     * @throws IllegalStateException se a entrada do console for encerrada
     */
    void executar();
}
