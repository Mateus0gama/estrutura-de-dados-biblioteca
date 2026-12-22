package biblioteca.testes;

import biblioteca.dados.DadosCatalogo;
import biblioteca.interfaceconsole.Entrada;
import biblioteca.interfaceconsole.MenuAdministracao;
import biblioteca.interfaceconsole.MenuCatalogo;
import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.Exemplar;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoAdministracao;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoHistorico;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * Teste do submenu do catálogo, simulando um atendente que digita uma sequência de operações,
 * inclusive erros e tentativas recusadas. O menu precisa sobreviver a todas.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesMenuCatalogo}.</p>
 */
public class TestesMenuCatalogo {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa o teste.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        String[] digitado = {
                "1", "978-0001",                                       // ISBN duplicado -> erro
                "1", "978-0007", "Grafos", "", "Ana Luz", "Sertão",
                "3000", "2022", "Computação", "grafos, , redes",       // ano inválido e depois válido
                "2", "978-0007", "PAT-0001", "2",                      // patrimônio duplicado -> erro
                "3", "978-0007", "", "Volume 1", "", "", "x", "2023", "", "-", // edita três campos
                "3", "978-0007", "", "", "", "", "", "", "",           // edita sem mudar nada
                "4", "2", "grafos",                                    // pesquisa por título
                "4", "2", "zzz",                                       // pesquisa sem resultado
                "5", "1",                                              // lista do primeiro ao último
                "5", "3", "1", "2", "0",                               // navega: já é o primeiro; avança
                "6", "978-0004",                                       // disponibilidade
                "10", "PAT-0003",                                      // identifica exemplar pelo patrimônio e mostra o ISBN
                "7",                                                   // opção reservada
                "8", "PAT-0007", "3",                                  // exemplar em manutenção
                "11", "978-0001", "s",                                 // tem exemplares -> erro
                "11", "978-0007", "n",                                 // desiste da remoção
                "11", "978-0007", "s",                                 // remove
                "5", "2",                                              // lista do último ao primeiro
                "12", "978-0007",                                      // restaura
                "99", "abc",                                           // opções inválidas -> erro
                "0"
        };
        String texto = String.join("\n", digitado) + "\n";
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada entrada = new Entrada(new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(tela, true, StandardCharsets.UTF_8));
        ServicoCatalogo servico = new ServicoCatalogo(new Relogio(LocalDate.of(2026, 12, 1)));
        DadosCatalogo.carregar(servico);
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 1));
        ServicoHistorico historico = new ServicoHistorico(relogio);
        ServicoAdministracao administracao = new ServicoAdministracao(servico, historico);
        MenuAdministracao menuAdministracao =
                new MenuAdministracao(entrada, administracao, historico, relogio);

        boolean terminou = true;
        try {
            new MenuCatalogo(entrada, servico, administracao, menuAdministracao).executar();
        } catch (RuntimeException e) {
            terminou = false;
            System.out.println("Exceção inesperada: " + e);
        }
        String saida = tela.toString(StandardCharsets.UTF_8);

        verificar("O menu percorre todo o roteiro e termina ao escolher 0", terminou);
        verificar("Recusou ISBN duplicado", saida.contains("Já existe um título com o ISBN/código 978-0001."));
        verificar("Recusou ano inválido e perguntou de novo", saida.contains("entre 1000 e 2027"));
        verificar("Cadastrou o título novo", saida.contains("Título cadastrado com sucesso"));
        verificar("Recusou patrimônio duplicado", saida.contains("Já existe um exemplar"));
        DadosBibliograficos d = servico.obterPorIsbn("978-0007").getDados();
        verificar("Edição mudou só os campos digitados", d.titulo().equals("Grafos")
                && d.subtitulo().equals("Volume 1") && d.autor().equals("Ana Luz")
                && d.ano() == 2023 && d.palavrasChave().isEmpty());
        verificar("Edição só com ENTER não altera nada", saida.contains("Nenhum dado foi alterado."));
        verificar("Pesquisa sem resultado avisa o usuário", saida.contains("Nenhum título encontrado."));
        verificar("Pesquisa encontrou um título", saida.contains("Total: 1 título(s)."));
        verificar("Navegação avisou que já era o primeiro", saida.contains("Este já é o primeiro título."));
        verificar("Mostrou a disponibilidade", saida.contains("  Total         : 3"));
        verificar("Consulta de exemplar mostra patrimônio e ISBN associados",
            saida.contains("Patrimônio: PAT-0003 | ISBN: 978-0002"));
        verificar("Opção reservada informa que está em desenvolvimento",
                saida.contains("Esta opção ainda está em desenvolvimento."));
        verificar("Recusou remover título com exemplares", saida.contains("tem exemplares cadastrados"));
        verificar("Aceitou desistir da remoção", saida.contains("Nenhum título foi removido."));
        verificar("Depois da remoção, a listagem reversa tem 6 títulos e começa no último",
                saida.substring(saida.indexOf("Título removido.")).contains("Total: 6 título(s).")
                        && saida.lastIndexOf("978-0006  ") < saida.lastIndexOf("978-0005  "));
        verificar("Restaurou o título", servico.quantidade() == 7);
        verificar("Opção 8 colocou o exemplar em manutenção",
                servico.obterExemplar("PAT-0007").getSituacao() == Exemplar.Situacao.EM_MANUTENCAO);
        verificar("Cadastros, edição, manutenção, remoção e restauração ficaram no histórico",
                historico.quantidade() == 5);

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.out.println("--- Tela simulada (para diagnóstico) ---");
            System.out.println(saida);
            System.exit(1);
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
