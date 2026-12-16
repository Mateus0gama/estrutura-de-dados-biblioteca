package biblioteca.servico;

/**
 * Parâmetros da política da biblioteca: limites, prazos e valor da multa.
 *
 * <p>É um {@code record}, portanto <b>imutável</b>: depois de criada, a política
 * não muda durante a execução. Os valores são definidos no {@code Main} e
 * entregues às classes de serviço. Os valores são validados na criação.</p>
 *
 * @param limiteEmprestimos        máximo de empréstimos simultâneos por usuário
 * @param multaDiaria              multa simulada por dia de atraso, em reais
 * @param prazoEmprestimoDias      prazo de empréstimo, em dias
 * @param diasRenovacao            dias acrescentados em uma renovação
 * @param prazoRetiradaReservaDias prazo para retirar uma reserva atendida, em dias
 */
public record PoliticaBiblioteca(
        int limiteEmprestimos,
        double multaDiaria,
        int prazoEmprestimoDias,
        int diasRenovacao,
        int prazoRetiradaReservaDias) {

    /**
     * Valida os parâmetros na criação do record.
     *
     * @throws RegraNegocioException se algum prazo ou limite for menor ou igual
     *                               a zero, ou se a multa for negativa
     */
    public PoliticaBiblioteca {
        if (limiteEmprestimos <= 0) {
            throw new RegraNegocioException("O limite de empréstimos deve ser maior que zero.");
        }
        if (multaDiaria < 0) {
            throw new RegraNegocioException("A multa diária não pode ser negativa.");
        }
        if (prazoEmprestimoDias <= 0) {
            throw new RegraNegocioException("O prazo de empréstimo deve ser maior que zero.");
        }
        if (diasRenovacao <= 0) {
            throw new RegraNegocioException("O prazo de renovação deve ser maior que zero.");
        }
        if (prazoRetiradaReservaDias <= 0) {
            throw new RegraNegocioException("O prazo de retirada da reserva deve ser maior que zero.");
        }
    }

    /**
     * Política padrão descrita no README: limite de 3 empréstimos, multa de
     * R$ 1,50 por dia, prazo de 14 dias, renovação de 7 dias e retirada de
     * reserva em 2 dias.
     *
     * @return política com os valores padrão do projeto
     */
    public static PoliticaBiblioteca padrao() {
        return new PoliticaBiblioteca(3, 1.50, 14, 7, 2);
    }
}
