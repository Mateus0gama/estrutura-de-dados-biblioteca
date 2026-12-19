package biblioteca.modelo;

/**
 * Quantidade de exemplares de um título em cada situação (RF07).
 *
 * <p>Exemplares baixados saíram do acervo, por isso não entram em nenhuma contagem. Os
 * danificados e perdidos entram no total, para que ele seja sempre a soma das parcelas.</p>
 *
 * @param disponiveis  livres para empréstimo
 * @param emprestados  com usuários
 * @param reservados   separados para retirada
 * @param emManutencao em reparo
 * @param danificados  danificados
 * @param perdidos     não localizados
 */
public record Disponibilidade(int disponiveis, int emprestados, int reservados,
                              int emManutencao, int danificados, int perdidos) {

    /**
     * Conta os exemplares de um título. O(e), com <i>e</i> exemplares.
     *
     * @param titulo título consultado
     * @return contagem por situação
     */
    public static Disponibilidade de(Titulo titulo) {
        return new Disponibilidade(
                titulo.contar(Exemplar.Situacao.DISPONIVEL),
                titulo.contar(Exemplar.Situacao.EMPRESTADO),
                titulo.contar(Exemplar.Situacao.RESERVADO),
                titulo.contar(Exemplar.Situacao.EM_MANUTENCAO),
                titulo.contar(Exemplar.Situacao.DANIFICADO),
                titulo.contar(Exemplar.Situacao.PERDIDO));
    }

    /** @return total de exemplares no acervo, sem os baixados */
    public int total() {
        return disponiveis + emprestados + reservados + emManutencao + danificados + perdidos;
    }
}
