package biblioteca.testes;

import biblioteca.interfaceconsole.Entrada;
import biblioteca.interfaceconsole.Menu;
import biblioteca.interfaceconsole.MenuPrincipal;
import biblioteca.interfaceconsole.MenuUsuarios;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoUsuario;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * Testes do menu principal (RF28): navegação, módulos em desenvolvimento,
 * registro de módulos reais, opções inválidas e erros vindos de submenus.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesMenuPrincipal}.</p>
 */
public class TestesMenuPrincipal {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa todos os testes.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        navegacaoCompleta();
        registroSubstituiModuloEmDesenvolvimento();
        erroDeSubmenuNaoDerrubaOSistema();
        registroInvalidoELancadoComoErroDeProgramacao();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    private static String rodar(MenuPrincipal menu, ByteArrayOutputStream tela) {
        menu.executar();
        return tela.toString(StandardCharsets.UTF_8);
    }

    private static Entrada simular(ByteArrayOutputStream tela, String... linhas) {
        String texto = String.join("\n", linhas) + "\n";
        return new Entrada(new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(tela, true, StandardCharsets.UTF_8));
    }

    private static void navegacaoCompleta() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        // 3 = módulo em desenvolvimento; 9 e x = inválidas; 2 -> cadastra e volta (0); 0 = sair
        Entrada e = simular(tela, "3", "9", "x",
                "2", "1", "2024001", "Maria", "SI", "m@t.com", "0", "0");
        ServicoUsuario servico = new ServicoUsuario();
        MenuPrincipal menu = new MenuPrincipal(e, new Relogio(LocalDate.of(2026, 12, 25)));
        menu.registrar(2, new MenuUsuarios(e, servico));
        String saida = rodar(menu, tela);

        verificar("Cabeçalho mostra a data simulada no formato dd/mm/aaaa", saida.contains("Data do sistema: 25/12/2026"));
        verificar("Lista as 8 opções e a de sair",
                saida.contains("1 - Catálogo") && saida.contains("8 - Administração") && saida.contains("0 - Sair"));
        verificar("Módulo não integrado informa 'em desenvolvimento'",
                saida.contains("\"Empréstimos\" ainda está em desenvolvimento"));
        verificar("Opção fora do intervalo é recusada", saida.contains("entre 0 e 8"));
        verificar("Opção não numérica é recusada", saida.contains("número inteiro"));
        verificar("Opção 2 abre o submenu de Usuários e o cadastro funciona", servico.quantidade() == 1);
        verificar("Opção 0 encerra com mensagem de despedida", saida.contains("Sistema encerrado"));
    }

    private static void registroSubstituiModuloEmDesenvolvimento() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada e = simular(tela, "5", "0");
        boolean[] chamado = {false};
        MenuPrincipal menu = new MenuPrincipal(e, new Relogio());
        menu.registrar(5, () -> chamado[0] = true);
        String saida = rodar(menu, tela);
        verificar("Menu registrado é chamado no lugar do provisório", chamado[0]);
        verificar("Módulo registrado não mostra 'em desenvolvimento'", !saida.contains("em desenvolvimento"));
    }

    private static void erroDeSubmenuNaoDerrubaOSistema() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada e = simular(tela, "6", "0");
        MenuPrincipal menu = new MenuPrincipal(e, new Relogio());
        menu.registrar(6, () -> {
            throw new RegraNegocioException("Falha simulada no módulo.");
        });
        String saida = rodar(menu, tela);
        verificar("Erro de regra de negócio vindo de submenu é mostrado e o menu continua",
                saida.contains("[ERRO] Falha simulada no módulo.") && saida.contains("Sistema encerrado"));
    }

    private static void registroInvalidoELancadoComoErroDeProgramacao() {
        MenuPrincipal menu = new MenuPrincipal(simular(new ByteArrayOutputStream(), "0"), new Relogio());
        Menu qualquer = () -> { };
        verificar("Registrar na opção 0 é recusado", lanca(() -> menu.registrar(0, qualquer)));
        verificar("Registrar na opção 9 é recusado", lanca(() -> menu.registrar(9, qualquer)));
        verificar("Registrar menu nulo é recusado", lanca(() -> menu.registrar(1, null)));
    }

    // ------------------------------------------------------------ apoio

    private static boolean lanca(Runnable acao) {
        try {
            acao.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static void verificar(String descricao, boolean condicao) {
        if (condicao) {
            aprovados++;
            System.out.println("[OK]    " + descricao);
        } else {
            reprovados++;
            System.out.println("[FALHA] " + descricao);
        }
    }
}
