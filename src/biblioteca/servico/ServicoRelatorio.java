package biblioteca.servico;

import biblioteca.modelo.Emprestimo;
import biblioteca.modelo.Titulo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Serviço responsável pelos relatórios de circulação
 * da biblioteca (RF23, RF24 e RF25).
 */
public class ServicoRelatorio {

    private final Supplier<? extends Iterable<Emprestimo>>
            fonteEmprestimos;

    private final Relogio relogio;
    private final BigDecimal multaDiaria;

    public ServicoRelatorio(
            Supplier<? extends Iterable<Emprestimo>> fonteEmprestimos,
            Relogio relogio,
            BigDecimal multaDiaria) {

        this.fonteEmprestimos =
                Objects.requireNonNull(fonteEmprestimos);

        this.relogio = Objects.requireNonNull(relogio);

        this.multaDiaria = Objects.requireNonNull(multaDiaria);

        if (multaDiaria.signum() < 0) {
            throw new RegraNegocioException(
                    "O valor da multa não pode ser negativo.");
        }
    }

    /**
     * Resultado individual de um ranking.
     */
    public record Ranking(
            String identificador,
            int quantidade
    ) {
    }

    /**
     * Informações de um empréstimo atrasado.
     */
    public record Atraso(
            Emprestimo emprestimo,
            long diasAtraso,
            BigDecimal multaEstimada
    ) {
    }

    /**
     * RF23 - Ranking de títulos emprestados no período.
     */
    public List<Ranking> titulosMaisEmprestados(
            LocalDate inicio, LocalDate fim) {

        if (inicio == null || fim == null
                || inicio.isAfter(fim)) {

            throw new RegraNegocioException(
                    "Período inválido.");
        }

        Map<String, Integer> contagem = new HashMap<>();

        for (Emprestimo emprestimo : fonteEmprestimos.get()) {

            LocalDate data =
                    emprestimo.getDataEmprestimo();

            if (!data.isBefore(inicio)
                    && !data.isAfter(fim)) {

                String isbn = Titulo.normalizarIsbn(
                        emprestimo.getIsbn());

                contagem.merge(isbn, 1, Integer::sum);
            }
        }

        return ordenarRanking(contagem);
    }

    /**
     * RF24 - Empréstimos atualmente atrasados.
     */
    public List<Atraso> emprestimosAtrasados() {

        List<Atraso> atrasados = new ArrayList<>();

        LocalDate hoje = relogio.hoje();

        for (Emprestimo emprestimo : fonteEmprestimos.get()) {

            if (emprestimo.estaAtivo()
                    && emprestimo.estaAtrasadoEm(hoje)) {

                long dias = ChronoUnit.DAYS.between(
                        emprestimo.getDataPrevista(), hoje);

                BigDecimal multa = multaDiaria.multiply(
                        BigDecimal.valueOf(dias));

                atrasados.add(new Atraso(
                        emprestimo, dias, multa));
            }
        }

        atrasados.sort(
                Comparator.comparingLong(
                        Atraso::diasAtraso).reversed());

        return atrasados;
    }

    /**
     * RF24 - Consulta as multas registradas.
     */
    public List<Emprestimo> multasRegistradas() {

        List<Emprestimo> resultado = new ArrayList<>();

        for (Emprestimo emprestimo : fonteEmprestimos.get()) {

            BigDecimal multa = emprestimo.getMulta();

            if (multa != null && multa.signum() > 0) {
                resultado.add(emprestimo);
            }
        }

        return resultado;
    }

    /**
     * RF25 - Ranking dos usuários com maior quantidade
     * de empréstimos em todo o histórico.
     */
    public List<Ranking> usuariosMaisEmprestimos() {

        Map<String, Integer> contagem = new HashMap<>();

        for (Emprestimo emprestimo : fonteEmprestimos.get()) {

            contagem.merge(
                    emprestimo.getMatricula(),
                    1,
                    Integer::sum
            );
        }

        return ordenarRanking(contagem);
    }

    /**
     * Ordena os rankings por quantidade decrescente.
     * Em caso de empate, ordena pelo identificador.
     */
    private List<Ranking> ordenarRanking(
            Map<String, Integer> contagem) {

        List<Ranking> resultado = new ArrayList<>();

        contagem.forEach((identificador, quantidade) ->
                resultado.add(
                        new Ranking(identificador, quantidade)));

        resultado.sort(
                Comparator.comparingInt(Ranking::quantidade)
                        .reversed()
                        .thenComparing(Ranking::identificador));

        return resultado;
    }
}