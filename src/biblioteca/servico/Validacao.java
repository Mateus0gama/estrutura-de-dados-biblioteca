package biblioteca.servico;

/**
 * Métodos utilitários de validação de dados, reutilizáveis por todos os módulos.
 *
 * <p>Todos os métodos lançam {@link RegraNegocioException} com mensagem
 * compreensível quando o dado é inválido. Classe utilitária: não instanciar.</p>
 */
public final class Validacao {

    /** Impede a criação de instâncias. */
    private Validacao() {
    }

    /**
     * Garante que um texto obrigatório foi informado.
     *
     * @param valor texto recebido (pode ser nulo)
     * @param campo nome do campo, usado na mensagem de erro
     * @return o texto sem espaços no início e no fim
     * @throws RegraNegocioException se o texto for nulo ou só tiver espaços
     */
    public static String textoObrigatorio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new RegraNegocioException("O campo \"" + campo + "\" é obrigatório.");
        }
        return valor.trim();
    }
}
