package biblioteca.servico;

import biblioteca.estruturas.ListaDuplamenteEncadeada;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;

/**
 * Serviço responsável pelos filtros do catálogo (RF27).
 * Reutiliza as informações do catálogo compartilhado.
 */
public class ServicoFiltro {

    private final ServicoCatalogo catalogo;

    /**
     * Inicializa o serviço de filtros.
     *
     * @param catalogo serviço de catálogo
     */
    public ServicoFiltro(ServicoCatalogo catalogo) {
        this.catalogo = catalogo;
    }

    /**
     * Filtra títulos por categoria.
     *
     * @param categoria categoria pesquisada
     * @return títulos encontrados
     */
    public ListaDuplamenteEncadeada<Titulo> porCategoria(
            String categoria) {

        return catalogo.pesquisar(
                CampoBusca.CATEGORIA, categoria);
    }

    /**
     * Filtra títulos por autor.
     *
     * @param autor autor pesquisado
     * @return títulos encontrados
     */
    public ListaDuplamenteEncadeada<Titulo> porAutor(
            String autor) {

        return catalogo.pesquisar(
                CampoBusca.AUTOR, autor);
    }

    /**
     * Filtra títulos pela existência de exemplares
     * disponíveis para empréstimo.
     *
     * @param disponivel disponibilidade desejada
     * @return títulos encontrados
     */
    public ListaDuplamenteEncadeada<Titulo> porDisponibilidade(
            boolean disponivel) {

        return catalogo.filtrar(titulo ->
                titulo.buscarExemplar(
                        Exemplar.Situacao.DISPONIVEL
                ).isPresent() == disponivel
        );
    }

    /**
     * Filtra exemplares pela situação informada.
     *
     * Complexidade: O(T + E).
     *
     * @param situacao situação pesquisada
     * @return exemplares encontrados
     */
    public ListaDuplamenteEncadeada<Exemplar> porSituacao(
            Exemplar.Situacao situacao) {

        if (situacao == null) {
            throw new RegraNegocioException(
                    "Informe a situação do exemplar.");
        }

        ListaDuplamenteEncadeada<Exemplar> resultado =
                new ListaDuplamenteEncadeada<>();

        for (Titulo titulo : catalogo.listar()) {

            for (Exemplar exemplar : titulo.getExemplares()) {

                if (exemplar.getSituacao() == situacao) {
                    resultado.inserirNoFim(exemplar);
                }
            }
        }

        return resultado;
    }
}