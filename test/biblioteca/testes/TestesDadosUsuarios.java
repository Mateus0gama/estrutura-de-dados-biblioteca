package biblioteca.testes;

import biblioteca.dados.DadosUsuarios;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoUsuario;

/**
 * Testes dos dados de demonstração de usuários.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesDadosUsuarios}.</p>
 */
public class TestesDadosUsuarios {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa os testes.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        ServicoUsuario s = new ServicoUsuario();
        DadosUsuarios.carregar(s);

        verificar("Carrega 4 usuários", s.quantidade() == 4);
        verificar("Maria e João existem com as matrículas do README",
                s.obterPorMatricula("2024001").getNome().equals("Maria")
                        && s.obterPorMatricula("2024002").getNome().equals("João"));
        verificar("Todos nascem ativos, sem bloqueio e aptos a emprestar",
                s.listar().stream().allMatch(u -> u.isAtivo() && !u.isBloqueado() && u.podeEmprestar()));

        boolean recusou = false;
        try {
            DadosUsuarios.carregar(s);
        } catch (RegraNegocioException e) {
            recusou = true;
        }
        verificar("Carregar duas vezes é recusado por matrícula duplicada, sem criar cópias",
                recusou && s.quantidade() == 4);

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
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
