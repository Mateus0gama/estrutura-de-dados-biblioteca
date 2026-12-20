package biblioteca.servico;

import java.time.LocalDate;

/**
 * Relógio do sistema, com <b>data atual simulada</b>.
 *
 * <p>Todas as regras de negócio devem obter a data por {@link #hoje()} e
 * <b>nunca</b> por {@code LocalDate.now()}. Assim é possível simular atrasos
 * de devolução, multas e expiração de reservas durante os testes e a
 * demonstração.</p>
 *
 * <p>Decisão de implementação: é uma classe comum (não estática), criada no
 * {@code Main} e entregue aos serviços que precisam dela. Isso evita estado
 * global e permite criar relógios independentes nos testes.</p>
 */
public class Relogio {

    private LocalDate dataAtual;

    /** Cria um relógio que começa na data real do computador. */
    public Relogio() {
        this(LocalDate.now());
    }

    /**
     * Cria um relógio começando em uma data específica.
     *
     * @param dataInicial data de partida; não pode ser nula
     * @throws RegraNegocioException se a data for nula
     */
    public Relogio(LocalDate dataInicial) {
        this.dataAtual = validar(dataInicial);
    }

    /**
     * Retorna a data atual do sistema (simulada).
     *
     * @return data de "hoje" para todas as regras de negócio
     */
    public LocalDate hoje() {
        return dataAtual;
    }

    /**
     * Define a data atual simulada.
     *
     * @param data nova data; não pode ser nula
     * @throws RegraNegocioException se a data for nula
     */
    public void definirHoje(LocalDate data) {
        this.dataAtual = validar(data);
    }

    /**
     * Avança a data atual simulada.
     *
     * @param dias quantidade de dias a avançar (deve ser maior que zero)
     * @throws RegraNegocioException se {@code dias} for menor ou igual a zero
     */
    public void avancarDias(int dias) {
        if (dias <= 0) {
            throw new RegraNegocioException("A quantidade de dias deve ser maior que zero.");
        }
        this.dataAtual = dataAtual.plusDays(dias);
    }

    private static LocalDate validar(LocalDate data) {
        if (data == null) {
            throw new RegraNegocioException("A data não pode ser vazia.");
        }
        return data;
    }
}
