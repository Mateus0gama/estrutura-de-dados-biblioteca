package biblioteca.estruturas;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Fila FIFO encadeada própria (sem usar java.util.Queue / LinkedList).
 * Enfileirar e desenfileirar: O(1). Remoção/posição/inserção por índice: O(n).
 */

public class Fila<T> implements Iterable<T> {

    private static final class No<E> {
        final E valor;
        No<E> proximo;

        No(E valor) {
            this.valor = valor;
        }
    }

    private No<T> frente;
    private No<T> cauda;
    private int tamanho;

    public void enfileirar(T valor) {
        Objects.requireNonNull(valor, "Elemento não pode ser nulo.");
        No<T> novo = new No<>(valor);
        if (cauda == null) {
            frente = novo;
            cauda = novo;
        } else {
            cauda.proximo = novo;
            cauda = novo;
        }
        tamanho++;
    }

    public T desenfileirar() {
        if (frente == null) {
            throw new NoSuchElementException("Fila vazia.");
        }
        T valor = frente.valor;
        frente = frente.proximo;
        if (frente == null) {
            cauda = null;
        }
        tamanho--;
        return valor;
    }

    public T espiar() {
        if (frente == null) {
            throw new NoSuchElementException("Fila vazia.");
        }
        return frente.valor;
    }

    public boolean estaVazia() {
        return tamanho == 0;
    }

    public int tamanho() {
        return tamanho;
    }

    /**
     * Remove o primeiro elemento que satisfaz o predicado, preservando a ordem dos demais.
     */
    public boolean remover(Predicate<T> predicado) {
        Objects.requireNonNull(predicado, "Predicado não pode ser nulo.");
        No<T> anterior = null;
        No<T> atual = frente;
        while (atual != null) {
            if (predicado.test(atual.valor)) {
                if (anterior == null) {
                    frente = atual.proximo;
                } else {
                    anterior.proximo = atual.proximo;
                }
                if (atual == cauda) {
                    cauda = anterior;
                }
                tamanho--;
                return true;
            }
            anterior = atual;
            atual = atual.proximo;
        }
        return false;
    }

    /**
     * Retorna a posição 1-based do elemento na fila, ou -1 se não estiver presente.
     */
    public int posicaoDe(Predicate<T> predicado) {
        Objects.requireNonNull(predicado, "Predicado não pode ser nulo.");
        int pos = 1;
        No<T> atual = frente;
        while (atual != null) {
            if (predicado.test(atual.valor)) {
                return pos;
            }
            atual = atual.proximo;
            pos++;
        }
        return -1;
    }

    /**
     * Insere na posição 1-based (usado para desfazer cancelamento mantendo a posição original).
     */
    public void inserirNaPosicao(int posicaoUmBaseado, T valor) {
        Objects.requireNonNull(valor, "Elemento não pode ser nulo.");
        if (posicaoUmBaseado <= 1 || frente == null) {
            No<T> novo = new No<>(valor);
            novo.proximo = frente;
            frente = novo;
            if (cauda == null) {
                cauda = novo;
            }
            tamanho++;
            return;
        }
        if (posicaoUmBaseado > tamanho) {
            enfileirar(valor);
            return;
        }
        No<T> anterior = frente;
        for (int i = 2; i < posicaoUmBaseado && anterior.proximo != null; i++) {
            anterior = anterior.proximo;
        }
        No<T> novo = new No<>(valor);
        novo.proximo = anterior.proximo;
        anterior.proximo = novo;
        tamanho++;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private No<T> atual = frente;

            @Override
            public boolean hasNext() {
                return atual != null;
            }

            @Override
            public T next() {
                if (atual == null) {
                    throw new NoSuchElementException();
                }
                T valor = atual.valor;
                atual = atual.proximo;
                return valor;
            }
        };
    }
}