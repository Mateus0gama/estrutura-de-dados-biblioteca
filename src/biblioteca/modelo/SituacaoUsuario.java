package biblioteca.modelo;

/**
 * Situação cadastral de um usuário da biblioteca.
 *
 * <p>Não confundir com o <b>bloqueio</b>, que é uma restrição temporária
 * (por exemplo, multa pendente) controlada à parte em {@link Usuario}.
 * Um usuário inativo nunca pode emprestar nem retirar reservas.</p>
 */
public enum SituacaoUsuario {

    /** Usuário com cadastro vigente. */
    ATIVO("Ativo"),

    /** Usuário desligado ou sem vínculo. Mantido para preservar o histórico. */
    INATIVO("Inativo");

    private final String descricao;

    SituacaoUsuario(String descricao) {
        this.descricao = descricao;
    }

    /** @return nome amigável para exibição nos menus e relatórios */
    public String getDescricao() {
        return descricao;
    }
}
