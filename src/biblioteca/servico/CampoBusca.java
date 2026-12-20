package biblioteca.servico;

/** Campos pelos quais o catálogo pode ser pesquisado (RF05). */
public enum CampoBusca {
    /** ISBN ou código, com correspondência exata. */
    ISBN("ISBN/código"),
    /** Trecho do título ou do subtítulo. */
    TITULO("Título"),
    /** Trecho do nome do autor. */
    AUTOR("Autor"),
    /** Trecho da categoria. */
    CATEGORIA("Categoria"),
    /** Trecho de alguma das palavras-chave. */
    PALAVRA_CHAVE("Palavra-chave");

    /** Texto mostrado ao usuário. */
    private final String descricao;

    CampoBusca(String descricao) {
        this.descricao = descricao;
    }

    /** @return nome amigável para exibição nos menus */
    public String getDescricao() {
        return descricao;
    }
}
