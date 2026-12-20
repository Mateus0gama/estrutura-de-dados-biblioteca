package biblioteca;

import biblioteca.dados.DadosCatalogo;
import biblioteca.dados.DadosUsuarios;
import biblioteca.interfaceconsole.Entrada;
import biblioteca.interfaceconsole.MenuCatalogo;
import biblioteca.interfaceconsole.MenuPrincipal;
import biblioteca.interfaceconsole.MenuUsuarios;
import biblioteca.interfaceconsole.MenuReservas;
import biblioteca.servico.PoliticaBiblioteca;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;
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

        // Dados fictícios de demonstração (cada módulo carrega os seus).
        DadosCatalogo.carregar(servicoCatalogo);
        DadosUsuarios.carregar(servicoUsuario);

        MenuPrincipal menu = new MenuPrincipal(entrada, relogio);
        menu.registrar(1, new MenuCatalogo(entrada, servicoCatalogo));
        menu.registrar(2, new MenuUsuarios(entrada, servicoUsuario));
        // Cada integrante registra o seu módulo aqui:
        // menu.registrar(3, new MenuEmprestimos(...));
        menu.registrar(5, new MenuReservas(entrada, servicoCatalogo, servicoUsuario, politica, relogio));
        // menu.registrar(7, new MenuRelatorios(...));
        // menu.registrar(8, new MenuAdministracao(...));

        try {
            menu.executar();
        } catch (IllegalStateException e) {
            entrada.info("");
            entrada.info("Entrada encerrada. Até logo!");
        }
    }
}
