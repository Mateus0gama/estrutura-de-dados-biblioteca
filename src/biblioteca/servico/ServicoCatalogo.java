package biblioteca.servico;

import biblioteca.estruturas.ListaDuplamenteEncadeada;
import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.Disponibilidade;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Serviço do catálogo: títulos e exemplares (RF01, RF02, RF04, RF05, RF06 e RF07).
 *
 * <p>Os títulos ficam em uma {@link ListaDuplamenteEncadeada}, na ordem de cadastro. O sistema
 * deve ter uma única instância desta classe, criada no {@code Main} e entregue aos módulos.</p>
 *
 * <p><b>Invariantes:</b> não existem dois títulos com o mesmo ISBN, nem dois exemplares com o
 * mesmo código patrimonial. O ISBN de um título removido também não pode ser reaproveitado,
 * porque restaurá-lo criaria dois títulos iguais.</p>
 *
 * <p>Nas complexidades, <i>T</i> é a quantidade de títulos e <i>E</i> a de exemplares por título.</p>
 */
public class ServicoCatalogo {

    /** Menor ano de publicação aceito. */
    public static final int ANO_MINIMO = 1000;

    /** Catálogo completo, incluindo os títulos removidos logicamente. */
    private final ListaDuplamenteEncadeada<Titulo> titulos = new ListaDuplamenteEncadeada<>();
    /** Relógio do sistema, usado para validar o ano de publicação. */
    private final Relogio relogio;

    /**
     * Cria um catálogo vazio.
     *
     * @param relogio relógio do sistema
     */
    public ServicoCatalogo(Relogio relogio) {
        this.relogio = relogio;
    }

    // ------------------------------------------------------------ títulos

    /**
     * Cadastra um título (RF01). Complexidade: O(T), porque antes da inserção, que é O(1), é
     * preciso verificar se o ISBN já existe.
     *
     * @param isbn  ISBN ou código único
     * @param dados dados bibliográficos
     * @return título cadastrado
     * @throws RegraNegocioException se o ISBN já existir ou se algum dado for inválido
     */
    public Titulo cadastrarTitulo(String isbn, DadosBibliograficos dados) {
        verificarIsbnLivre(isbn);
        Titulo titulo = new Titulo(isbn, dados);
        validarAno(dados.ano());
        titulos.inserirNoFim(titulo);
        return titulo;
    }

    /**
     * Confirma que o ISBN ainda não foi usado, nem por título removido. Complexidade: O(T).
     *
     * @param isbn ISBN ou código a verificar
     * @throws RegraNegocioException se o ISBN for vazio ou já estiver em uso
     */
    public void verificarIsbnLivre(String isbn) {
        Predicate<Titulo> mesmoIsbn = comIsbn(isbn);
        if (titulos.buscar(mesmoIsbn).isPresent()) {
            throw new RegraNegocioException("Já existe um título com o ISBN/código " + isbn.trim() + ".");
        }
        if (titulos.buscarRemovido(mesmoIsbn).isPresent()) {
            throw new RegraNegocioException("O ISBN/código " + isbn.trim()
                    + " pertence a um título removido. Restaure-o em vez de recadastrar.");
        }
    }

    /**
     * Troca os dados bibliográficos de um título, preservando o ISBN (RF04). Complexidade: O(T).
     *
     * <p>Para desfazer, guarde o valor devolvido e chame este mesmo método com ele.</p>
     *
     * @param isbn  ISBN do título
     * @param novos novos dados
     * @return dados que estavam no título antes da edição
     * @throws RegraNegocioException se o título não existir ou se algum dado for inválido; nesse
     *                               caso, nada é alterado
     */
    public DadosBibliograficos editarTitulo(String isbn, DadosBibliograficos novos) {
        DadosBibliograficos anteriores = obterPorIsbn(isbn).getDados();
        if (novos == null) {
            throw new RegraNegocioException("Informe os dados bibliográficos.");
        }
        validarAno(novos.ano());
        titulos.atualizar(comIsbn(isbn), titulo -> titulo.setDados(novos));
        return anteriores;
    }

    /**
     * Remove logicamente um título: ele sai do catálogo, mas o registro é mantido e pode ser
     * recuperado por {@link #restaurarTitulo}. Complexidade: O(T).
     *
     * <p>Só é possível remover um título que não tenha exemplares, nem mesmo baixados. Assim, o
     * histórico de empréstimos nunca aponta para um título que saiu do catálogo.</p>
     *
     * @param isbn ISBN do título
     * @return título removido
     * @throws RegraNegocioException se o título não existir ou se tiver algum
     *                               exemplar cadastrado
     */
    public Titulo removerTitulo(String isbn) {
        Titulo titulo = obterPorIsbn(isbn);
        if (titulo.temExemplares()) {
            throw new RegraNegocioException(
                    "O título tem exemplares cadastrados e não pode ser removido.");
        }
        titulos.removerLogicamente(comIsbn(isbn));
        return titulo;
    }

    /**
     * Desfaz a remoção lógica de um título, que volta à posição original. Complexidade: O(T).
     *
     * @param isbn ISBN do título removido
     * @return título restaurado
     * @throws RegraNegocioException se não houver título removido com esse ISBN
     */
    public Titulo restaurarTitulo(String isbn) {
        return titulos.restaurar(comIsbn(isbn)).orElseThrow(() ->
                new RegraNegocioException("Não há título removido com o ISBN/código " + isbn.trim() + "."));
    }

    /**
     * Obtém um título que deve existir. Complexidade: O(T).
     *
     * @param isbn ISBN ou código
     * @return título encontrado
     * @throws RegraNegocioException se não houver título com esse ISBN
     */
    public Titulo obterPorIsbn(String isbn) {
        return titulos.buscar(comIsbn(isbn)).orElseThrow(() ->
                new RegraNegocioException("Título não encontrado: ISBN/código " + isbn.trim() + "."));
    }

    // --------------------------------------------------------- exemplares

    /**
     * Cadastra um exemplar físico vinculado a um título (RF02). Complexidade: O(T·E), por causa
     * da verificação do código patrimonial em todo o acervo.
     *
     * @param isbn   ISBN do título
     * @param codigo código patrimonial
     * @param estado estado de conservação
     * @return exemplar cadastrado, com situação disponível
     * @throws RegraNegocioException se o título não existir, se o código já estiver em uso ou se
     *                               algum dado for inválido
     */
    public Exemplar cadastrarExemplar(String isbn, String codigo, EstadoConservacao estado) {
        Titulo titulo = obterPorIsbn(isbn);
        if (titulos.buscar(comExemplar(codigo)).isPresent()) {
            throw new RegraNegocioException("Já existe um exemplar com o código patrimonial "
                    + Exemplar.normalizarCodigo(codigo) + ".");
        }
        Exemplar exemplar = new Exemplar(codigo, titulo, estado);
        titulo.adicionarExemplar(exemplar);
        return exemplar;
    }

    /**
     * Remove logicamente um exemplar cadastrado por engano. Existe para desfazer o cadastro; para
     * retirar do acervo um exemplar que já circulou, o correto é a baixa. Complexidade: O(T·E).
     *
     * <p>Este serviço não conhece os empréstimos. Quem chama deve confirmar que o exemplar nunca
     * circulou.</p>
     *
     * @param codigo código patrimonial
     * @return exemplar removido
     * @throws RegraNegocioException se o exemplar não existir ou não estiver disponível
     */
    public Exemplar removerExemplar(String codigo) {
        Exemplar exemplar = obterExemplar(codigo);
        if (exemplar.getSituacao() != Exemplar.Situacao.DISPONIVEL) {
            throw new RegraNegocioException("Só é possível remover um exemplar disponível.");
        }
        exemplar.getTitulo().removerExemplar(exemplar);
        return exemplar;
    }

    /**
     * Obtém um exemplar, que deve existir, pelo código patrimonial. Complexidade: O(T·E).
     *
     * @param codigo código patrimonial
     * @return exemplar encontrado
     * @throws RegraNegocioException se não houver exemplar com esse código
     */
    public Exemplar obterExemplar(String codigo) {
        String procurado = Exemplar.normalizarCodigo(codigo);
        return titulos.buscar(comExemplar(codigo))
                .flatMap(titulo -> titulo.buscarExemplar(procurado))
                .orElseThrow(() -> new RegraNegocioException(
                        "Exemplar não encontrado: código patrimonial " + procurado + "."));
    }

    /**
     * Busca um exemplar do título que possa ser emprestado agora. Complexidade: O(T + E).
     *
     * @param isbn ISBN do título
     * @return exemplar disponível, ou vazio se não houver
     * @throws RegraNegocioException se o título não existir
     */
    public Optional<Exemplar> buscarExemplarDisponivel(String isbn) {
        return obterPorIsbn(isbn).buscarExemplar(Exemplar.Situacao.DISPONIVEL);
    }

    /**
     * Conta os exemplares de um título por situação (RF07). Complexidade: O(T + E).
     *
     * @param isbn ISBN do título
     * @return contagem por situação
     * @throws RegraNegocioException se o título não existir
     */
    public Disponibilidade consultarDisponibilidade(String isbn) {
        return Disponibilidade.de(obterPorIsbn(isbn));
    }

    // ------------------------------------------------ pesquisa e percurso

    /**
     * Pesquisa títulos por um dos campos (RF05). O ISBN exige correspondência exata; os demais
     * campos aceitam parte do texto e ignoram acentos e maiúsculas. Complexidade: O(T), ou
     * O(T·p) por palavra-chave, com <i>p</i> palavras-chave por título.
     *
     * @param campo campo da pesquisa
     * @param termo texto procurado
     * @return títulos encontrados, na ordem do catálogo
     * @throws RegraNegocioException se o termo estiver vazio
     */
    public ListaDuplamenteEncadeada<Titulo> pesquisar(CampoBusca campo, String termo) {
        String procurado = Validacao.textoObrigatorio(termo, "Termo da pesquisa");
        return switch (campo) {
            case ISBN -> filtrar(comIsbn(procurado));
            case TITULO -> filtrar(t -> contem(t.getNomeCompleto(), procurado));
            case AUTOR -> filtrar(t -> contem(t.getDados().autor(), procurado));
            case CATEGORIA -> filtrar(t -> contem(t.getDados().categoria(), procurado));
            case PALAVRA_CHAVE -> filtrar(t -> temPalavraChave(t, procurado));
        };
    }

    /**
     * Seleciona os títulos que atendem a uma condição qualquer. Complexidade: O(T).
     *
     * @param criterio condição desejada
     * @return títulos selecionados, na ordem do catálogo
     */
    public ListaDuplamenteEncadeada<Titulo> filtrar(Predicate<Titulo> criterio) {
        return titulos.buscarTodos(criterio);
    }

    /**
     * Percorre o catálogo do primeiro ao último título (RF06). Complexidade: O(T).
     *
     * @return percurso para usar em um {@code for}
     */
    public Iterable<Titulo> listar() {
        return titulos;
    }

    /**
     * Percorre o catálogo do último ao primeiro título (RF06). Complexidade: O(T).
     *
     * @return percurso para usar em um {@code for}
     */
    public Iterable<Titulo> listarDoFimAoInicio() {
        return titulos.doFimAoInicio();
    }

    /**
     * Cria um cursor para navegar título a título (RF06).
     *
     * @return cursor posicionado no primeiro título
     */
    public ListaDuplamenteEncadeada<Titulo>.Cursor navegar() {
        return titulos.cursor();
    }

    /** @return quantidade de títulos no catálogo, sem os removidos */
    public int quantidade() {
        return titulos.tamanho();
    }

    /** @return maior ano aceito: o seguinte ao atual, para permitir lançamentos anunciados */
    public int anoMaximo() {
        return relogio.hoje().getYear() + 1;
    }

    // -------------------------------------------------------------- apoio

    /** Recusa anos de publicação fora do intervalo aceito. */
    private void validarAno(int ano) {
        if (ano < ANO_MINIMO || ano > anoMaximo()) {
            throw new RegraNegocioException(
                    "O ano deve estar entre " + ANO_MINIMO + " e " + anoMaximo() + ".");
        }
    }

    /** Cria a condição "tem este ISBN", usada nas buscas da lista. */
    private static Predicate<Titulo> comIsbn(String isbn) {
        String procurado = Titulo.normalizarIsbn(isbn);
        return titulo -> Titulo.normalizarIsbn(titulo.getIsbn()).equals(procurado);
    }

    /** Cria a condição "possui o exemplar com este código". */
    private static Predicate<Titulo> comExemplar(String codigo) {
        String procurado = Exemplar.normalizarCodigo(codigo);
        return titulo -> titulo.buscarExemplar(procurado).isPresent();
    }

    /** Informa se alguma palavra-chave do título contém o termo. */
    private static boolean temPalavraChave(Titulo titulo, String termo) {
        for (String palavra : titulo.getDados().palavrasChave()) {
            if (contem(palavra, termo)) {
                return true;
            }
        }
        return false;
    }

    /** Informa se o texto contém o termo, ignorando acentos e maiúsculas. */
    private static boolean contem(String texto, String termo) {
        return simplificar(texto).contains(simplificar(termo));
    }

    /** Separa os acentos das letras, descarta-os e passa para minúsculas. */
    private static String simplificar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
