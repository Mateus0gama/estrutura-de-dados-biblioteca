package biblioteca.modelo;

/** Estado físico de um exemplar. Não define, sozinho, se ele pode ser emprestado. */
public enum EstadoConservacao {
    /** Sem sinais de uso. */
    NOVO("Novo"),
    /** Poucos sinais de uso. */
    BOM("Bom"),
    /** Desgaste visível, mas legível e completo. */
    REGULAR("Regular"),
    /** Muito desgastado. */
    RUIM("Ruim");

    /** Texto mostrado ao usuário. */
    private final String descricao;

    EstadoConservacao(String descricao) {
        this.descricao = descricao;
    }

    /** @return nome amigável para exibição nos menus e relatórios */
    public String getDescricao() {
        return descricao;
    }
}
