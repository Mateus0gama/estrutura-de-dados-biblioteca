package biblioteca.modelo;

import java.time.LocalDate;

public class Reserva {

    public enum Situacao {
        PENDENTE("Pendente"),
        ATENDIDA("Atendida"),
        CANCELADA("Cancelada"),
        EXPIRADA("Expirada");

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
    private final LocalDate dataLimite;
    private Situacao situacao;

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