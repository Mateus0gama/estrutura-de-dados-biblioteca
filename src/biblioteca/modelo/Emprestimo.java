package biblioteca.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Emprestimo {
    
    private final int id;
    private final String matricula;
    private final String patrimonio;
    private final String isbn;
    private final LocalDate dataEmprestimo;
    private LocalDate dataPrevista;
    private LocalDate dataDevolucao;
    private int renovacoes;
    private BigDecimal multa = BigDecimal.ZERO;

    public Emprestimo(int id, String matricula, String patrimonio, String isbn, LocalDate dataEmprestimo, LocalDate dataPrevista) {
        this.id = id;
        this.matricula = matricula;
        this.patrimonio = patrimonio;
        this.isbn = isbn;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevista = dataPrevista;
    }

    public int getId() { 
        return id; 
    }
    
    public String getMatricula() { 
        return matricula;
    }

    public String getPatrimonio() { 
        return patrimonio; 
    }

    public String getIsbn() {
        return isbn;
    }
    
    public LocalDate getDataEmprestimo() { 
        return dataEmprestimo; 
    }

    
    public LocalDate getDataPrevista() { 
        return dataPrevista; 
    }

    public void setDataPrevista(LocalDate novaData) { 
        this.dataPrevista = novaData; 
    }

    public LocalDate getDataDevolucao() { 
        return dataDevolucao; 
    }
    
    public int getRenovacoes() { 
        return renovacoes; 
    }

    public BigDecimal getMulta() {
        return multa; 
    }

    public boolean estaAtivo() {
        return dataDevolucao == null;
    }

    public void registrarRenovacao() { 
        renovacoes++; 
    }  

    public void registrarDevolucao(LocalDate data, BigDecimal valorMulta) {
        this.dataDevolucao = data;
        this.multa = valorMulta;
    }

    public boolean estaAtrasadoEm(LocalDate hoje) {
        return estaAtivo() && hoje.isAfter(dataPrevista);
    }

}
