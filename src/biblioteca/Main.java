package biblioteca;

import biblioteca.dados.DadosCatalogo;
import biblioteca.dados.DadosUsuarios;
import biblioteca.interfaceconsole.Entrada;
import biblioteca.interfaceconsole.MenuAdministracao;
import biblioteca.interfaceconsole.MenuCatalogo;
import biblioteca.interfaceconsole.MenuPrincipal;
import biblioteca.interfaceconsole.MenuUsuarios;
import biblioteca.interfaceconsole.MenuReservas;
import biblioteca.interfaceconsole.MenuEmprestimos;
import biblioteca.interfaceconsole.MenuDevolucoes;
import biblioteca.interfaceconsole.MenuMultas;
import biblioteca.interfaceconsole.MenuRelatorios;
import biblioteca.servico.PoliticaBiblioteca;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoAdministracao;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoEmprestimo;
import biblioteca.servico.ServicoHistorico;
import biblioteca.servico.ServicoRelatorios;
import biblioteca.servico.ServicoReserva;
import biblioteca.servico.ServicoUsuario;

/**
 * Ponto de entrada do Sistema de Gestão de Biblioteca Universitária.
 *
 * <p>Monta os objetos do sistema (relógio, política, serviços e menus) e
 * inicia o menu principal. Cada módulo é ligado ao menu principal por uma
 * linha {@code menu.registrar(numero, menuDoModulo)}.</p>
 */
public class Main {

    /**
     * Inicia o sistema.
     *
     * @param args argumentos de linha de comando (não utilizados)
     */
    public static void main(String[] args) {
        Entrada entrada = new Entrada();
        Relogio relogio = new Relogio();

        // Parâmetros da política (limite, multa e prazos). Serão entregues aos
        // serviços de empréstimo e reserva quando esses módulos forem integrados.
        PoliticaBiblioteca politica = PoliticaBiblioteca.padrao();

        ServicoCatalogo servicoCatalogo = new ServicoCatalogo(relogio);
        ServicoUsuario servicoUsuario = new ServicoUsuario();
        ServicoHistorico servicoHistorico = new ServicoHistorico(relogio);
        ServicoAdministracao servicoAdministracao =
                new ServicoAdministracao(servicoCatalogo, servicoHistorico);


         // Um único ServicoReserva é compartilhado por reservas e empréstimos: a devolução
        // precisa atender a mesma fila que o menu de reservas consulta.
        ServicoReserva servicoReserva = new ServicoReserva(servicoCatalogo, servicoUsuario, relogio);
        ServicoEmprestimo servicoEmprestimo = new ServicoEmprestimo(
                servicoCatalogo, servicoUsuario, servicoReserva, servicoHistorico, relogio, politica);
        ServicoRelatorios servicoRelatorios = new ServicoRelatorios(
                servicoCatalogo, servicoUsuario, servicoEmprestimo);        

        // Dados fictícios de demonstração (cada módulo carrega os seus).
        DadosCatalogo.carregar(servicoCatalogo);
        DadosUsuarios.carregar(servicoUsuario);

        MenuAdministracao menuAdministracao = new MenuAdministracao(
                entrada, servicoAdministracao, servicoHistorico, relogio);

        MenuPrincipal menu = new MenuPrincipal(entrada, relogio);
        menu.registrar(1, new MenuCatalogo(
                entrada, servicoCatalogo, servicoAdministracao, menuAdministracao));
        menu.registrar(2, new MenuUsuarios(entrada, servicoUsuario));
        menu.registrar(3, new MenuEmprestimos(entrada, servicoEmprestimo));
        menu.registrar(4, new MenuDevolucoes(entrada, servicoEmprestimo));
        menu.registrar(5, new MenuReservas(entrada, servicoReserva, servicoCatalogo, relogio));
        menu.registrar(6, new MenuMultas(entrada, servicoEmprestimo));
        menu.registrar(7, new MenuRelatorios(entrada, servicoRelatorios));
        menu.registrar(8, menuAdministracao);

        try {
            menu.executar();
        } catch (IllegalStateException e) {
            entrada.info("");
            entrada.info("Entrada encerrada. Até logo!");
        }
    }
}
