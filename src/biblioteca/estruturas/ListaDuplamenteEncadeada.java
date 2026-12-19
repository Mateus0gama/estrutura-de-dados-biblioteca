package biblioteca.estruturas;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Lista duplamente encadeada genérica, implementada sem usar coleções prontas do Java.
 *
 * <p>Cada nó guarda uma referência para o nó anterior e outra para o próximo, o que permite
 * percorrer a lista nos dois sentidos. A lista guarda o primeiro nó
 * ({@code cabeca}) e o último ({@code cauda}).</p>
 *
 * <p><b>Remoção lógica:</b> remover um elemento apenas marca o nó como removido. O nó continua
 * encadeado, mas é ignorado por buscas e percursos, e pode ser restaurado na mesma posição.
 * Essa decisão preserva o histórico e torna o "desfazer" simples.</p>
 *
 * <p><b>Invariantes:</b></p>
 * <ul>
 *   <li>{@code cabeca == null} se, e somente se, {@code cauda == null};</li>
 *   <li>{@code cabeca.anterior == null} e {@code cauda.proximo == null};</li>
 *   <li>para todo nó {@code n} com próximo, {@code n.proximo.anterior == n};</li>
 *   <li>{@code tamanho} é a quantidade de nós não removidos.</li>
 * </ul>
 *
 * <p>Nas complexidades abaixo, <i>n</i> é o total de nós, incluindo os removidos logicamente.</p>
 *
 * @param <T> tipo dos elementos armazenados
 */
public class ListaDuplamenteEncadeada<T> implements Iterable<T> {

    /** Nó da lista: o dado e as ligações com os vizinhos. */
    private static class No<T> {
        /** Elemento armazenado. */
        private final T dado;
        /** Nó anterior; nulo no primeiro nó. */
        private No<T> anterior;
        /** Próximo nó; nulo no último nó. */
        private No<T> proximo;
        /** Marca da remoção lógica. */
        private boolean removido;

        private No(T dado) {
            this.dado = dado;
        }
    }

    /** Primeiro nó, ou nulo se nada foi inserido. */
    private No<T> cabeca;
    /** Último nó; é o que torna a inserção no fim O(1). */
    private No<T> cauda;
    /** Quantidade de nós não removidos; evita recontar a lista. */
    private int tamanho;

    /**
     * Insere um elemento no fim da lista. Complexidade: O(1), pois a lista guarda o último nó.
     *
     * @param dado elemento a inserir
     * @throws IllegalArgumentException se o elemento for nulo
     */
    public void inserirNoFim(T dado) {
        if (dado == null) {
            throw new IllegalArgumentException("A lista não aceita elementos nulos.");
        }
        No<T> novo = new No<>(dado);
        if (cabeca == null) {
            cabeca = novo;
        } else {
            novo.anterior = cauda;
            cauda.proximo = novo;
        }
        cauda = novo;
        tamanho++;
    }

    /**
     * Busca o primeiro elemento não removido que atende ao critério. Complexidade: O(n).
     *
     * @param criterio condição procurada
     * @return o elemento encontrado, ou vazio se não houver
     */
    public Optional<T> buscar(Predicate<T> criterio) {
        No<T> no = localizar(criterio, false);
        return no == null ? Optional.empty() : Optional.of(no.dado);
    }

    /**
     * Busca o primeiro elemento <b>removido logicamente</b> que atende ao critério.
     * Complexidade: O(n).
     *
     * @param criterio condição procurada
     * @return o elemento encontrado, ou vazio se não houver
     */
    public Optional<T> buscarRemovido(Predicate<T> criterio) {
        No<T> no = localizar(criterio, true);
        return no == null ? Optional.empty() : Optional.of(no.dado);
    }

    /**
     * Consulta o primeiro elemento não removido. Complexidade: O(1), ou O(k) se os <i>k</i>
     * primeiros nós estiverem removidos.
     *
     * @return o primeiro elemento, ou vazio se não houver
     */
    public Optional<T> primeiro() {
        No<T> no = ativoParaFrente(cabeca);
        return no == null ? Optional.empty() : Optional.of(no.dado);
    }

    /**
     * Consulta o último elemento não removido. Complexidade: O(1), ou O(k) se os <i>k</i>
     * últimos nós estiverem removidos.
     *
     * @return o último elemento, ou vazio se não houver
     */
    public Optional<T> ultimo() {
        No<T> no = ativoParaTras(cauda);
        return no == null ? Optional.empty() : Optional.of(no.dado);
    }

    /**
     * Reúne em uma nova lista todos os elementos não removidos que atendem ao critério,
     * na mesma ordem. Complexidade: O(n).
     *
     * @param criterio condição procurada
     * @return nova lista com os resultados, possivelmente vazia
     */
    public ListaDuplamenteEncadeada<T> buscarTodos(Predicate<T> criterio) {
        ListaDuplamenteEncadeada<T> resultado = new ListaDuplamenteEncadeada<>();
        for (T dado : this) {
            if (criterio.test(dado)) {
                resultado.inserirNoFim(dado);
            }
        }
        return resultado;
    }

    /**
     * Localiza o primeiro elemento que atende ao critério e aplica a alteração sobre ele.
     * Complexidade: O(n) por causa da busca.
     *
     * @param criterio  condição que identifica o elemento
     * @param alteracao mudança a aplicar no elemento encontrado
     * @return {@code true} se o elemento foi encontrado e alterado
     */
    public boolean atualizar(Predicate<T> criterio, Consumer<T> alteracao) {
        No<T> no = localizar(criterio, false);
        if (no == null) {
            return false;
        }
        alteracao.accept(no.dado);
        return true;
    }

    /**
     * Remove logicamente o primeiro elemento que atende ao critério: o nó é marcado como
     * removido, mas permanece encadeado. Complexidade: O(n) por causa da busca.
     *
     * @param criterio condição que identifica o elemento
     * @return o elemento removido, ou vazio se não houver
     */
    public Optional<T> removerLogicamente(Predicate<T> criterio) {
        No<T> no = localizar(criterio, false);
        if (no == null) {
            return Optional.empty();
        }
        no.removido = true;
        tamanho--;
        return Optional.of(no.dado);
    }

    /**
     * Desfaz a remoção lógica do primeiro elemento removido que atende ao critério. Ele volta
     * à posição original, porque o nó nunca saiu do encadeamento. Complexidade: O(n).
     *
     * @param criterio condição que identifica o elemento
     * @return o elemento restaurado, ou vazio se não houver
     */
    public Optional<T> restaurar(Predicate<T> criterio) {
        No<T> no = localizar(criterio, true);
        if (no == null) {
            return Optional.empty();
        }
        no.removido = false;
        tamanho++;
        return Optional.of(no.dado);
    }

    /**
     * Informa a quantidade de elementos não removidos. Complexidade: O(1).
     *
     * @return quantidade de elementos ativos
     */
    public int tamanho() {
        return tamanho;
    }

    /**
     * Informa se não há elementos ativos. Complexidade: O(1).
     *
     * @return {@code true} se a lista não tiver elementos ativos
     */
    public boolean estaVazia() {
        return tamanho == 0;
    }

    /**
     * Percurso do primeiro ao último elemento; é o que permite usar a lista em um
     * {@code for (T item : lista)}. O percurso completo é O(n).
     *
     * @return iterador no sentido início → fim
     */
    @Override
    public Iterator<T> iterator() {
        return new Percurso(true);
    }

    /**
     * Percurso do último ao primeiro elemento, usando as referências {@code anterior}.
     * O percurso completo é O(n).
     *
     * @return percurso no sentido fim → início, para usar em um {@code for}
     */
    public Iterable<T> doFimAoInicio() {
        return () -> new Percurso(false);
    }

    /**
     * Cria um cursor posicionado no primeiro elemento, para avançar e voltar um a um.
     *
     * @return cursor de navegação
     */
    public Cursor cursor() {
        return new Cursor();
    }

    /** Procura, a partir do início, um nó com a marca de remoção informada. O(n). */
    private No<T> localizar(Predicate<T> criterio, boolean removido) {
        No<T> atual = cabeca;
        while (atual != null) {
            if (atual.removido == removido && criterio.test(atual.dado)) {
                return atual;
            }
            atual = atual.proximo;
        }
        return null;
    }

    /** Devolve o próprio nó ou o primeiro não removido depois dele; nulo se acabar a lista. */
    private No<T> ativoParaFrente(No<T> no) {
        while (no != null && no.removido) {
            no = no.proximo;
        }
        return no;
    }

    /** Devolve o próprio nó ou o primeiro não removido antes dele; nulo se acabar a lista. */
    private No<T> ativoParaTras(No<T> no) {
        while (no != null && no.removido) {
            no = no.anterior;
        }
        return no;
    }

    /** Iterador que percorre os elementos ativos em um dos dois sentidos. */
    private class Percurso implements Iterator<T> {
        /** Sentido do percurso: {@code true} segue {@code proximo}; {@code false}, {@code anterior}. */
        private final boolean paraFrente;
        /** Nó que será entregue em seguida; nulo quando o percurso acabou. */
        private No<T> atual;

        private Percurso(boolean paraFrente) {
            this.paraFrente = paraFrente;
            this.atual = paraFrente ? ativoParaFrente(cabeca) : ativoParaTras(cauda);
        }

        @Override
        public boolean hasNext() {
            return atual != null;
        }

        @Override
        public T next() {
            if (atual == null) {
                throw new NoSuchElementException("Fim do percurso.");
            }
            T dado = atual.dado;
            atual = paraFrente ? ativoParaFrente(atual.proximo) : ativoParaTras(atual.anterior);
            return dado;
        }
    }

    /**
     * Cursor que aponta para um elemento e se move para o vizinho seguinte ou anterior.
     * Cada passo é O(1), exceto quando precisa pular nós removidos logicamente.
     */
    public class Cursor {
        /** Nó apontado; nulo apenas se a lista não tiver elementos ativos. */
        private No<T> atual = ativoParaFrente(cabeca);

        private Cursor() {
        }

        /**
         * Devolve o elemento apontado.
         *
         * @return elemento atual
         * @throws NoSuchElementException se a lista não tiver elementos ativos
         */
        public T atual() {
            if (atual == null) {
                throw new NoSuchElementException("A lista está vazia.");
            }
            return atual.dado;
        }

        /**
         * Move para o próximo elemento. No último, o cursor não sai do lugar.
         *
         * @return {@code true} se conseguiu avançar
         */
        public boolean avancar() {
            return moverPara(atual == null ? null : ativoParaFrente(atual.proximo));
        }

        /**
         * Move para o elemento anterior. No primeiro, o cursor não sai do lugar.
         *
         * @return {@code true} se conseguiu voltar
         */
        public boolean voltar() {
            return moverPara(atual == null ? null : ativoParaTras(atual.anterior));
        }

        /** Move o cursor para o destino, ou o mantém onde está se o destino for nulo. */
        private boolean moverPara(No<T> destino) {
            if (destino == null) {
                return false;
            }
            atual = destino;
            return true;
        }
    }
}
