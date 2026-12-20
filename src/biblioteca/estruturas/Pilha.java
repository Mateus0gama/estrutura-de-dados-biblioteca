package biblioteca.estruturas;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Pilha encadeada (LIFO).
 *
 * @param <T> tipo dos elementos
 */
public class Pilha<T> implements Iterable<T> {

    private static class No<T> {
        private final T dado;
        private final No<T> abaixo;

        private No(T dado, No<T> abaixo) {
            this.dado = dado;
            this.abaixo = abaixo;
        }
    }

    private No<T> topo;
    private int tamanho;

    /** O(1). */
    public boolean estaVazia() {
        return topo == null;
    }

    /** O(1). */
    public int tamanho() {
        return tamanho;
    }

    /**
     * Coloca um elemento no topo. O(1).
     *
     * @throws IllegalArgumentException se o elemento for nulo
     */
    public void empilhar(T dado) {
        if (dado == null) {
            throw new IllegalArgumentException("A pilha não aceita elementos nulos.");
        }
        topo = new No<>(dado, topo);
        tamanho++;
    }

    /**
     * Retorna o topo sem retirá-lo. O(1).
     *
     * @throws NoSuchElementException se a pilha estiver vazia
     */
    public T espiar() {
        if (estaVazia()) {
            throw new NoSuchElementException("A pilha está vazia.");
        }
        return topo.dado;
    }

    /**
     * Retira e retorna o topo. O(1).
     *
     * @throws NoSuchElementException se a pilha estiver vazia
     */
    public T desempilhar() {
        T dado = espiar();
        topo = topo.abaixo;
        tamanho--;
        return dado;
    }

    /** Percorre do topo até a base sem alterar a pilha. O(n). */
    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private No<T> atual = topo;

            @Override
            public boolean hasNext() {
                return atual != null;
            }

            @Override
            public T next() {
                if (atual == null) {
                    throw new NoSuchElementException();
                }
                T dado = atual.dado;
                atual = atual.abaixo;
                return dado;
            }
        };
    }
}
