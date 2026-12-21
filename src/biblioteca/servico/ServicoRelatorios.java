package biblioteca.servico;

import biblioteca.modelo.Emprestimo;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;
import biblioteca.modelo.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Relatórios gerenciais (RF23 a RF26). Só lê dados e não altera nenhum estado.
 */
public class ServicoRelatorios {

    /**
     * Uma linha de ranking.
     *
     * @param descricao texto exibido (título ou usuário)
     * @param quantidade número de empréstimos no período
     */
    public record ItemRanking(String descricao, long quantidade) { }

    private final ServicoCatalogo catalogo;
    private final ServicoUsuario usuarios;
    private final ServicoEmprestimo emprestimos;

    public ServicoRelatorios(ServicoCatalogo catalogo, ServicoUsuario usuarios, ServicoEmprestimo emprestimos) {
        this.catalogo = Objects.requireNonNull(catalogo);
        this.usuarios = Objects.requireNonNull(usuarios);
        this.emprestimos = Objects.requireNonNull(emprestimos);
    }

    /**
     * Títulos mais emprestados em um período (RF23). Conta as retiradas entre {@code inicio} e {@code fim}, inclusive.
     *
     * @param inicio início do período
     * @param fim fim do período
     * @param limite quantos itens devolver
     * @return títulos do mais para o menos emprestado
     */
    public List<ItemRanking> titulosMaisEmprestados(LocalDate inicio, LocalDate fim, int limite) {
        validarPeriodo(inicio, fim);
        Map<String, Long> contagem = new HashMap<>();
        for (Emprestimo e : emprestimos.getMovimentacoes()) {
            if (dentroDoPeriodo(e.getDataEmprestimo(), inicio, fim)) {
                contagem.merge(e.getIsbn(), 1L, Long::sum);
            }
        }
        Map<String, String> nomes = new HashMap<>();
        for (Titulo t : catalogo.listar()) {
            nomes.put(t.getIsbn(), t.getNomeCompleto());
        }
        List<ItemRanking> ranking = new ArrayList<>();
        for (Map.Entry<String, Long> linha : contagem.entrySet()) {
            ranking.add(new ItemRanking(nomes.getOrDefault(linha.getKey(), linha.getKey()), linha.getValue()));
        }
        return ordenarELimitar(ranking, limite);
    }

    /**
     * Usuários com mais empréstimos em um período (RF25).
     *
     * @param inicio início do período
     * @param fim fim do período
     * @param limite quantos itens devolver
     * @return usuários do que mais retirou para o que menos retirou
     */
    public List<ItemRanking> usuariosComMaisEmprestimos(LocalDate inicio, LocalDate fim, int limite) {
        validarPeriodo(inicio, fim);
        Map<String, Long> contagem = new HashMap<>();
        for (Emprestimo e : emprestimos.getMovimentacoes()) {
            if (dentroDoPeriodo(e.getDataEmprestimo(), inicio, fim)) {
                contagem.merge(e.getMatricula(), 1L, Long::sum);
            }
        }
        List<ItemRanking> ranking = new ArrayList<>();
        for (Map.Entry<String, Long> linha : contagem.entrySet()) {
            String descricao = usuarios.buscarPorMatricula(linha.getKey())
                    .map(u -> u.getNome() + " (" + u.getMatricula() + ")")
                    .orElse(linha.getKey());
            ranking.add(new ItemRanking(descricao, linha.getValue()));
        }
        return ordenarELimitar(ranking, limite);
    }

    /**
     * Empréstimos em atraso na data atual (RF24).
     *
     * @return empréstimos ativos cujo prazo já passou
     */
    public List<Emprestimo> emprestimosAtrasados() {
        return emprestimos.emprestimosAtrasados();
    }

    /**
     * Usuários com multa simulada pendente (RF24).
     *
     * @return usuários com saldo devedor maior que zero
     */
    public List<Usuario> usuariosComMultaPendente() {
        List<Usuario> devedores = new ArrayList<>();
        for (Usuario u : usuarios.listar()) {
            if (u.getMultaPendente().signum() > 0) {
                devedores.add(u);
            }
        }
        return devedores;
    }

    /**
     * Quantidade de títulos e de exemplares em cada situação (RF26).
     *
     * @return mapa situação → quantidade de exemplares, além do número de títulos
     */
    public Indicadores indicadoresAcervo() {
        Map<Exemplar.Situacao, Integer> porSituacao = new EnumMap<>(Exemplar.Situacao.class);
        var dados = new ServicoIndicador(catalogo).calcular();
        porSituacao.put(Exemplar.Situacao.DISPONIVEL, dados.disponiveis());
        porSituacao.put(Exemplar.Situacao.EMPRESTADO, dados.emprestados());
        porSituacao.put(Exemplar.Situacao.RESERVADO, dados.reservados());
        porSituacao.put(Exemplar.Situacao.EM_MANUTENCAO, dados.emManutencao());
        porSituacao.put(Exemplar.Situacao.PERDIDO, dados.perdidos());
        porSituacao.put(Exemplar.Situacao.DANIFICADO, dados.danificados());
        porSituacao.put(Exemplar.Situacao.BAIXADO, dados.baixados());
        return new Indicadores(dados.titulosCadastrados(), porSituacao);
    }

    /**
     * Indicadores do acervo.
     *
     * @param titulos número de títulos cadastrados
     * @param exemplaresPorSituacao exemplares em cada situação
     */
    public record Indicadores(int titulos, Map<Exemplar.Situacao, Integer> exemplaresPorSituacao) { }

    private static void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null || fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final deve ser igual ou posterior à inicial.");
        }
    }

    private static boolean dentroDoPeriodo(LocalDate data, LocalDate inicio, LocalDate fim) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private static List<ItemRanking> ordenarELimitar(List<ItemRanking> itens, int limite) {
        itens.sort(Comparator.comparingLong(ItemRanking::quantidade).reversed()
                .thenComparing(ItemRanking::descricao));
        return itens.subList(0, Math.min(Math.max(limite, 0), itens.size()));
    }
}
