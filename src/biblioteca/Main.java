package biblioteca;

import biblioteca.servico.PoliticaBiblioteca;
import biblioteca.servico.Relogio;

/**
 * Ponto de entrada do Sistema de Gestão de Biblioteca Universitária.
 *
 * <p>Define a política da biblioteca (limites, prazos e multa) e o relógio
 * simulado. Nesta etapa apenas exibe a configuração; o carregamento dos dados
 * de demonstração e o menu principal serão ligados nas próximas etapas.</p>
 */
public class Main {

    /**
     * Inicia o sistema.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        PoliticaBiblioteca politica = PoliticaBiblioteca.padrao();
        Relogio relogio = new Relogio();

        System.out.println("=== Sistema de Biblioteca Universitária ===");
        System.out.println("Data atual do sistema : " + relogio.hoje());
        System.out.println("Prazo de empréstimo   : " + politica.prazoEmprestimoDias() + " dias");
        System.out.println("Limite de empréstimos : " + politica.limiteEmprestimos());
        System.out.println("Multa diária          : R$ " + String.format("%.2f", politica.multaDiaria()));
    }
}
