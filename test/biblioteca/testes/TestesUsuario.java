package biblioteca.testes;

import biblioteca.modelo.Usuario;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.ServicoUsuario;

/**
 * Testes do módulo de usuários (RF03 e RF04), incluindo o cenário obrigatório
 * "tentar cadastrar matrícula duplicada".
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesUsuario}. Imprime
 * uma linha [OK] ou [FALHA] por teste e encerra com código 1 se algum falhar.
 * Não usa bibliotecas externas.</p>
 */
public class TestesUsuario {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa todos os testes.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        cadastroValido();
        matriculaDuplicada();
        matriculaDuplicadaComEspacos();
        dadosInvalidos();
        edicaoPreservaMatricula();
        edicaoInvalidaNaoAlteraNada();
        buscaEUsuarioInexistente();
        inativoEBloqueadoNaoPodemEmprestar();
        listagemPreservaOrdemEEhSomenteLeitura();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    private static void cadastroValido() {
        ServicoUsuario s = new ServicoUsuario();
        Usuario u = s.cadastrar("2024001", "Maria", "Sistemas de Informação", "maria@teste.com");
        verificar("Cadastro válido: nasce ativo, sem bloqueio e conta 1 usuário",
                u.isAtivo() && !u.isBloqueado() && s.quantidade() == 1);
    }

    private static void matriculaDuplicada() {
        ServicoUsuario s = new ServicoUsuario();
        s.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        esperarErro("Matrícula duplicada é recusada",
                () -> s.cadastrar("2024001", "Outra Pessoa", "ADS", "outra@teste.com"),
                "Já existe");
        verificar("Após a recusa, continua 1 usuário e o original não foi alterado",
                s.quantidade() == 1 && s.obterPorMatricula("2024001").getNome().equals("Maria"));
    }

    private static void matriculaDuplicadaComEspacos() {
        ServicoUsuario s = new ServicoUsuario();
        s.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        esperarErro("Matrícula duplicada com espaços nas pontas também é recusada",
                () -> s.cadastrar("  2024001 ", "Outra", "ADS", "o@teste.com"),
                "Já existe");
    }

    private static void dadosInvalidos() {
        ServicoUsuario s = new ServicoUsuario();
        esperarErro("Nome vazio é recusado", () -> s.cadastrar("2024001", "  ", "SI", "c"), "Nome");
        esperarErro("Matrícula curta é recusada", () -> s.cadastrar("12", "A", "SI", "c"), "entre");
        esperarErro("Matrícula com símbolo é recusada", () -> s.cadastrar("20-24", "A", "SI", "c"), "letras e números");
        verificar("Nenhum cadastro inválido foi gravado", s.quantidade() == 0);
    }

    private static void edicaoPreservaMatricula() {
        ServicoUsuario s = new ServicoUsuario();
        s.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        Usuario u = s.editar("2024001", "Maria Souza", "ADS", "novo@teste.com");
        verificar("Edição altera os dados e preserva a matrícula",
                u.getMatricula().equals("2024001") && u.getNome().equals("Maria Souza")
                        && u.getCursoSetor().equals("ADS") && u.getContato().equals("novo@teste.com"));
    }

    private static void edicaoInvalidaNaoAlteraNada() {
        ServicoUsuario s = new ServicoUsuario();
        s.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        esperarErro("Edição com campo vazio é recusada",
                () -> s.editar("2024001", "Novo Nome", "", "x@teste.com"), "Curso/Setor");
        verificar("Edição inválida não altera nenhum dado (atômica)",
                s.obterPorMatricula("2024001").getNome().equals("Maria"));
    }

    private static void buscaEUsuarioInexistente() {
        ServicoUsuario s = new ServicoUsuario();
        s.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        verificar("Busca com espaços encontra o usuário", s.buscarPorMatricula(" 2024001 ").isPresent());
        verificar("Busca de matrícula inexistente retorna vazio", s.buscarPorMatricula("999").isEmpty());
        esperarErro("Obter usuário inexistente lança erro claro",
                () -> s.obterPorMatricula("999"), "não encontrado");
        esperarErro("Editar usuário inexistente lança erro",
                () -> s.editar("999", "A", "B", "C"), "não encontrado");
    }

    private static void inativoEBloqueadoNaoPodemEmprestar() {
        ServicoUsuario s = new ServicoUsuario();
        Usuario u = s.cadastrar("2024001", "Maria", "SI", "maria@teste.com");
        verificar("Usuário ativo e sem bloqueio pode emprestar", u.podeEmprestar());
        s.bloquear("2024001");
        verificar("Usuário bloqueado não pode emprestar", !u.podeEmprestar());
        s.desbloquear("2024001");
        verificar("Após desbloquear, pode emprestar de novo", u.podeEmprestar());
        s.inativar("2024001");
        verificar("Usuário inativo não pode emprestar", !u.podeEmprestar());
        s.ativar("2024001");
        verificar("Após reativar, pode emprestar", u.podeEmprestar());
    }

    private static void listagemPreservaOrdemEEhSomenteLeitura() {
        ServicoUsuario s = new ServicoUsuario();
        s.cadastrar("C03", "Carla", "SI", "c");
        s.cadastrar("A01", "Ana", "SI", "a");
        s.cadastrar("B02", "Bia", "SI", "b");
        verificar("Listagem preserva a ordem de cadastro",
                s.listar().get(0).getMatricula().equals("C03")
                        && s.listar().get(2).getMatricula().equals("B02"));
        boolean bloqueou = false;
        try {
            s.listar().clear();
        } catch (UnsupportedOperationException e) {
            bloqueou = true;
        }
        verificar("A lista retornada é somente leitura", bloqueou && s.quantidade() == 3);
    }

    // ------------------------------------------------------------ apoio

    private static void verificar(String descricao, boolean condicao) {
        if (condicao) {
            aprovados++;
            System.out.println("[OK]    " + descricao);
        } else {
            reprovados++;
            System.out.println("[FALHA] " + descricao);
        }
    }

    private static void esperarErro(String descricao, Runnable acao, String trechoDaMensagem) {
        try {
            acao.run();
            reprovados++;
            System.out.println("[FALHA] " + descricao + " (nenhum erro foi lançado)");
        } catch (RegraNegocioException e) {
            verificar(descricao + " -> \"" + e.getMessage() + "\"",
                    e.getMessage().contains(trechoDaMensagem));
        }
    }
}
