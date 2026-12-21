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

    public Reserva(int id, String matricula, String isbn, LocalDate dataReserva, LocalDate dataLimite) {
        this.id = id;
        this.matricula = matricula;
        this.isbn = isbn;
        this.dataReserva = dataReserva;
        this.dataLimite = dataLimite;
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

    public void atender() {
        this.situacao = Situacao.ATENDIDA;
    }

    /**
     * Marca a reserva como atendida com um exemplar separado para ela. O prazo de retirada
     * passa a contar a partir do atendimento, e não da data em que a reserva foi feita.
     *
     * @param codigoExemplar código patrimonial do exemplar separado
     * @param novoLimite último dia para retirar o exemplar
     */
    public void atenderComExemplar(String codigoExemplar, LocalDate novoLimite) {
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
        this.situacao = Situacao.RETIRADA;
    }
    
    public void cancelar() {
        this.situacao = Situacao.CANCELADA;
    }

    public void expirar() {
        this.situacao = Situacao.EXPIRADA;
    }

    public boolean estaPendente() {
        return situacao == Situacao.PENDENTE;
    }

    @Override
    public String toString() {
        return "ID: " + id + " | Aluno: " + matricula + " | ISBN: " + isbn
                + " | Limite: " + dataLimite + " | " + situacao.getDescricao();
    }
}