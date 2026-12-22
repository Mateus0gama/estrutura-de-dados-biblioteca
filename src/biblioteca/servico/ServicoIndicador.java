package biblioteca.servico;

import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;

/**
 * Serviço responsável pelos indicadores do acervo (RF26).
 */
public class ServicoIndicador {

    private final ServicoCatalogo catalogo;

    /**
     * Inicializa o serviço de indicadores.
     *
     * @param catalogo serviço de catálogo compartilhado
     */
    public ServicoIndicador(ServicoCatalogo catalogo) {
        this.catalogo = catalogo;
    }

    /**
     * Representa os indicadores do acervo.
     */
    public record Indicadores(
            int titulosCadastrados,
            int totalExemplares,
            int disponiveis,
            int emprestados,
            int reservados,
            int emManutencao,
            int perdidos,
            int danificados,
            int baixados
    ) {

        /**
         * Retorna o total de registros,
         * incluindo os exemplares baixados.
         */
        public int totalRegistros() {
            return totalExemplares + baixados;
        }
    }

    /**
     * Calcula os indicadores atuais do catálogo.
     *
     * Complexidade: O(T + E), sendo T o número de
     * títulos e E o número total de exemplares.
     *
     * @return indicadores atualizados
     */
    public Indicadores calcular() {

        int titulos = 0;
        int disponiveis = 0;
        int emprestados = 0;
        int reservados = 0;
        int emManutencao = 0;
        int perdidos = 0;
        int danificados = 0;
        int baixados = 0;

        for (Titulo titulo : catalogo.listar()) {

            titulos++;

            for (Exemplar exemplar : titulo.getExemplares()) {

                switch (exemplar.getSituacao()) {

                    case DISPONIVEL -> disponiveis++;

                    case EMPRESTADO -> emprestados++;

                    case RESERVADO -> reservados++;

                    case EM_MANUTENCAO -> emManutencao++;

                    case PERDIDO -> perdidos++;

                    case DANIFICADO -> danificados++;

                    case BAIXADO -> baixados++;
                }
            }
        }

        int totalExemplares = disponiveis
                + emprestados
                + reservados
                + emManutencao
                + perdidos
                + danificados;

        return new Indicadores(
                titulos,
                totalExemplares,
                disponiveis,
                emprestados,
                reservados,
                emManutencao,
                perdidos,
                danificados,
                baixados
        );
    }
}