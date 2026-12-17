package biblioteca.modelo;

public class Exemplar {
    public enum Situacao {
        DISPONIVEL, EMPRESTADO, RESERVADO, EM_MANUTENCAO, PERDIDO, DANIFICADO, BAIXADO
    } 

    public Situacao situacao = Situacao.DISPONIVEL;

    public Situacao getSituacao() {
        return situacao;
    }

    public void setSituacao(Situacao situacao) {
        this.situacao = situacao;
    }
}
