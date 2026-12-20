package biblioteca.modelo;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/** Registro imutável de uma operação do histórico. */
public final class Operacao {
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final long numero;
    private final LocalDate data;
    private final TipoOperacao tipo;
    private final String chave;
    private final String descricao;
    private final boolean reversivel;

    /**
     * @param chave objeto afetado, por exemplo {@code EXEMPLAR:PAT-0001}
     */
    public Operacao(long numero, LocalDate data, TipoOperacao tipo,
                    String chave, String descricao, boolean reversivel) {
        this.numero = numero;
        this.data = Objects.requireNonNull(data);
        this.tipo = Objects.requireNonNull(tipo);
        this.chave = Objects.requireNonNull(chave);
        this.descricao = Objects.requireNonNull(descricao);
        this.reversivel = reversivel;
    }

    public long getNumero() {
        return numero;
    }

    public LocalDate getData() {
        return data;
    }

    public TipoOperacao getTipo() {
        return tipo;
    }

    public String getChave() {
        return chave;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isReversivel() {
        return reversivel;
    }

    @Override
    public String toString() {
        return "#" + numero + " | " + data.format(FORMATO) + " | " + tipo + " | " + chave
                + " | " + descricao + (reversivel ? " [reversível]" : "");
    }
}
