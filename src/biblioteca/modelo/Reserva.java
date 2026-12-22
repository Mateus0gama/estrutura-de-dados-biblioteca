package biblioteca.modelo;

import java.time.LocalDate;

public class Reserva {

    public enum Situacao {
        PENDENTE("Pendente"),
        ATENDIDA("Atendida"),
        CANCELADA("Cancelada"),
        EXPIRADA("Expirada"),
        RETIRADA("Retirada");

        private final String descricao;

        Situacao(String descricao) {
            this.descricao = descricao;
        }

        public String getDescricao() {
            return descricao;
        }
    }

    private final int id;
    private final String matricula;
    private final String isbn;
    private final LocalDate dataReserva;
    private LocalDate dataLimite;
    private Situacao situacao;
    private String codigoExemplar;

    public Reserva(int id, String matricula, String isbn, LocalDate dataReserva) {
        this.id = id;
        this.matricula = matricula;
        this.isbn = isbn;
        this.dataReserva = dataReserva;
        this.situacao = Situacao.PENDENTE;
    }

    public int getId() {
        return id;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getIsbn() {
        return isbn;
    }

    public LocalDate getDataReserva() {
        return dataReserva;
    }

    public LocalDate getDataLimite() {
        return dataLimite;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    /**
     * Marca a reserva como atendida com um exemplar separado para ela. O prazo de retirada
     * passa a contar a partir do atendimento, e não da data em que a reserva foi feita.
     *
     * @param codigoExemplar código patrimonial do exemplar separado
     * @param novoLimite último dia para retirar o exemplar
     */
    public void atenderComExemplar(String codigoExemplar, LocalDate novoLimite) {
        if (situacao != Situacao.PENDENTE) {
            throw new IllegalStateException("Somente uma reserva PENDENTE pode ser atendida.");
        }
        if (codigoExemplar == null || codigoExemplar.isBlank() || novoLimite == null) {
            throw new IllegalArgumentException("Informe o exemplar e o prazo de retirada.");
        }
        this.codigoExemplar = codigoExemplar;
        this.dataLimite = novoLimite;
        this.situacao = Situacao.ATENDIDA;
    }

    /** @return código patrimonial do exemplar separado, ou {@code null} se ainda não atendida */
    public String getCodigoExemplar() {
        return codigoExemplar;
    }

    /** Marca a reserva como retirada: o exemplar virou empréstimo. */
    public void retirar() {
        if (situacao != Situacao.ATENDIDA) {
            throw new IllegalStateException("Somente uma reserva ATENDIDA pode ser retirada.");
        }
        this.situacao = Situacao.RETIRADA;
    }

    public void cancelar() {
        if (situacao != Situacao.PENDENTE && situacao != Situacao.ATENDIDA) {
            throw new IllegalStateException("Somente uma reserva ativa pode ser cancelada.");
        }
        this.situacao = Situacao.CANCELADA;
    }

    public void expirar() {
        if (situacao != Situacao.ATENDIDA || dataLimite == null) {
            throw new IllegalStateException("Somente uma reserva ATENDIDA com prazo pode expirar.");
        }
        this.situacao = Situacao.EXPIRADA;
    }

    public boolean estaPendente() {
        return situacao == Situacao.PENDENTE;
    }

    @Override
    public String toString() {
        String prazo;
        if (situacao == Situacao.PENDENTE) {
            prazo = " | Na fila, sem prazo de retirada";
        } else if (dataLimite != null) {
            prazo = " | Limite: " + dataLimite;
        } else {
            prazo = "";
        }
        return "ID: " + id + " | Aluno: " + matricula + " | ISBN: " + isbn
            + prazo + " | " + situacao.getDescricao();
    }
}