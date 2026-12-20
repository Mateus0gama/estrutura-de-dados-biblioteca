package biblioteca.testes;

import biblioteca.interfaceconsole.Entrada;
import biblioteca.interfaceconsole.MenuUsuarios;
import biblioteca.modelo.Usuario;
import biblioteca.servico.ServicoUsuario;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Teste do submenu de usuários, simulando um atendente que digita uma
 * sequência completa de operações, inclusive erros de digitação e tentativas
 * recusadas pelas regras de negócio. O menu precisa sobreviver a todas.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesMenuUsuarios}.</p>
 */
public class TestesMenuUsuarios {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa o teste.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        String[] digitado = {
                "1", "2024001", "Maria", "SI", "maria@teste.com",     // cadastra Maria
                "1", "2024001", "Outra", "ADS", "outra@teste.com",    // matrícula duplicada -> erro
                "1", "2024002", "João", "ADS", "joao@teste.com",      // cadastra João
                "2", "2024001", "", "Sistemas de Informação", "",     // edita só o curso
                "3", "999",                                           // busca inexistente -> erro
                "3", "2024001",                                       // busca existente
                "4",                                                  // lista
                "6", "2024001", "1",                                  // bloqueia Maria
                "5", "2024002", "2",                                  // inativa João
                "9",                                                  // opção inválida -> erro
                "abc",                                                // não numérico -> erro
                "0"                                                   // volta
        };
        String texto = String.join("\n", digitado) + "\n";
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada entrada = new Entrada(new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(tela, true, StandardCharsets.UTF_8));
        ServicoUsuario servico = new ServicoUsuario();

        boolean terminou = true;
        try {
            new MenuUsuarios(entrada, servico).executar();
        } catch (RuntimeException e) {
            terminou = false;
            System.out.println("Exceção inesperada: " + e);
        }
        String saida = tela.toString(StandardCharsets.UTF_8);

        verificar("O menu percorre todo o roteiro e termina ao escolher 0", terminou);
        verificar("Cadastrou exatamente 2 usuários (a duplicada foi recusada)", servico.quantidade() == 2);
        verificar("Mostrou mensagem de cadastro com sucesso", saida.contains("Usuário cadastrado com sucesso"));
        verificar("Mostrou erro de matrícula duplicada sem derrubar o menu", saida.contains("Já existe um usuário"));
        verificar("Mostrou erro de usuário não encontrado", saida.contains("Usuário não encontrado"));
        verificar("Mostrou erro de opção inválida do menu (fora do intervalo)", saida.contains("entre 0 e 6"));
        verificar("Mostrou erro de opção inválida do menu (não numérica)", saida.contains("número inteiro"));
        verificar("A listagem mostrou os dois usuários", saida.contains("Total: 2 usuário(s)."));

        Usuario maria = servico.obterPorMatricula("2024001");
        verificar("Edição com ENTER mantém nome e contato e altera só o curso",
                maria.getNome().equals("Maria") && maria.getContato().equals("maria@teste.com")
                        && maria.getCursoSetor().equals("Sistemas de Informação"));
        verificar("Maria ficou bloqueada", maria.isBloqueado() && !maria.podeEmprestar());
        verificar("João ficou inativo", !servico.obterPorMatricula("2024002").isAtivo());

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
