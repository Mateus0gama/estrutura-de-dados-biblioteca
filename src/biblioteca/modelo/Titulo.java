package biblioteca.modelo;

import biblioteca.estruturas.ListaDuplamenteEncadeada;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Validacao;

import java.util.Locale;
import java.util.Optional;

/**
 * Título do acervo (a obra), que pode ter vários {@link Exemplar exemplares} físicos.
 *
 * <p>O ISBN identifica o título e <b>não pode ser alterado</b>. Os demais dados ficam em
 * {@link DadosBibliograficos} e podem ser trocados (RF04).</p>
 */
public class Titulo {

    /** Identificador único, como foi digitado no cadastro. */
    private final String isbn;
    /** Dados editáveis; a edição troca o objeto inteiro. */
    private DadosBibliograficos dados;
    /** Exemplares físicos, na ordem de cadastro. */
    private final ListaDuplamenteEncadeada<Exemplar> exemplares = new ListaDuplamenteEncadeada<>();

    /**
     * Cria um título ainda sem exemplares.
     *
     * @param isbn  ISBN ou código único
     * @param dados dados bibliográficos
     * @throws RegraNegocioException se algum dado estiver ausente
     */
    public Titulo(String isbn, DadosBibliograficos dados) {
        normalizarIsbn(isbn);
        this.isbn = isbn.trim();
        setDados(dados);
    }

    /**
     * Reduz o ISBN/código à forma usada nas comparações: sem espaços nem hífens e em
     * maiúsculas. Assim, "978-0001" e "9780001" são o mesmo título.
     *
     * @param isbn valor digitado
     * @return valor para comparação
     * @throws RegraNegocioException se não sobrar nenhum caractere
     */
    public static String normalizarIsbn(String isbn) {
        String semSeparadores = isbn == null ? null : isbn.replaceAll("[\\s-]", "");
        return Validacao.textoObrigatorio(semSeparadores, "ISBN/código").toUpperCase(Locale.ROOT);
    }

    /**
     * Substitui os dados bibliográficos, mantendo o ISBN e os exemplares.
     *
     * @param novos novos dados
     * @throws RegraNegocioException se os dados forem nulos
     */
    public final void setDados(DadosBibliograficos novos) {
        if (novos == null) {
            throw new RegraNegocioException("Informe os dados bibliográficos.");
        }
        dados = novos;
    }

    /**
     * Vincula um exemplar a este título. Complexidade: O(1). Para cadastrar, use
     * {@code ServicoCatalogo.cadastrarExemplar}, que verifica se o código é único.
     *
     * @param exemplar exemplar criado para este título
     */
    public void adicionarExemplar(Exemplar exemplar) {
        exemplares.inserirNoFim(exemplar);
    }

    /**
     * Remove logicamente um exemplar deste título. Complexidade: O(e), com <i>e</i> exemplares.
     *
     * @param exemplar exemplar a remover
     */
    public void removerExemplar(Exemplar exemplar) {
        exemplares.removerLogicamente(e -> e == exemplar);
    }

    /**
     * Busca um exemplar deste título pelo código. Complexidade: O(e).
     *
     * @param codigo código patrimonial já padronizado
     * @return o exemplar, ou vazio se não pertencer a este título
     */
    public Optional<Exemplar> buscarExemplar(String codigo) {
        String chave = Exemplar.chaveCodigo(codigo);
        return exemplares.buscar(e -> Exemplar.chaveCodigo(e.getCodigoPatrimonial()).equals(chave));
    }

    /**
     * Busca o primeiro exemplar na situação informada. Complexidade: O(e).
     *
     * @param situacao situação procurada
     * @return o exemplar, ou vazio se não houver
     */
    public Optional<Exemplar> buscarExemplar(Exemplar.Situacao situacao) {
        return exemplares.buscar(e -> e.getSituacao() == situacao);
    }

    /**
     * Informa se o título tem exemplares, incluindo os baixados. Complexidade: O(1).
     *
     * @return {@code true} se houver algum exemplar cadastrado
     */
    public boolean temExemplares() {
        return !exemplares.estaVazia();
    }

    /**
     * Conta os exemplares em uma situação. Complexidade: O(e).
     *
     * @param situacao situação procurada
     * @return quantidade encontrada
     */
    public int contar(Exemplar.Situacao situacao) {
        int quantidade = 0;
        for (Exemplar exemplar : exemplares) {
            if (exemplar.getSituacao() == situacao) {
                quantidade++;
            }
        }
        return quantidade;
    }

    /** @return ISBN ou código único */
    public String getIsbn() {
        return isbn;
    }

    /** @return dados bibliográficos atuais */
    public DadosBibliograficos getDados() {
        return dados;
    }

    /** @return exemplares do título, apenas para percurso (inclui os baixados) */
    public Iterable<Exemplar> getExemplares() {
        return exemplares;
    }

    /** @return título com o subtítulo, quando houver */
    public String getNomeCompleto() {
        return dados.subtitulo().isEmpty() ? dados.titulo() : dados.titulo() + ": " + dados.subtitulo();
    }

    @Override
    public String toString() {
        return isbn + " | " + getNomeCompleto() + " | " + dados.autor() + " | "
                + dados.categoria() + " | " + dados.ano();
    }
}
