package biblioteca.servico;

/**
 * Exceção lançada quando uma regra de negócio ou uma validação é violada.
 *
 * <p>É uma exceção <b>não verificada</b> (RuntimeException) para que os serviços
 * não precisem declarar {@code throws} em todos os métodos. A camada de console
 * captura esta exceção e exibe {@link #getMessage()} ao usuário, sem encerrar
 * o programa.</p>
 *
 * <p>Convenção do grupo: todos os módulos usam esta classe para reportar erros
 * previsíveis (matrícula duplicada, usuário bloqueado, exemplar indisponível...).
 * A mensagem deve ser clara e escrita para o usuário final.</p>
 */
public class RegraNegocioException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Cria a exceção com a mensagem que será mostrada ao usuário.
     *
     * @param mensagem descrição do erro, em linguagem compreensível
     */
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
