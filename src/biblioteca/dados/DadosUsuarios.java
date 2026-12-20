package biblioteca.dados;

import biblioteca.servico.ServicoUsuario;

/**
 * Dados fictícios de usuários para demonstração e testes.
 *
 * <p>Os mesmos quatro usuários citados no roteiro de demonstração do README:
 * 2024001 (Maria), 2024002 (João), 2024003 (Paula) e 2024004 (Lucas). Todos
 * os nomes, cursos e contatos são inventados.</p>
 *
 * <p>Decisão de organização: cada módulo tem a sua própria classe de dados
 * neste pacote (por exemplo, {@code DadosCatalogo}), e o {@code Main} chama
 * cada uma. Assim ninguém precisa editar o arquivo de outra pessoa.</p>
 */
public final class DadosUsuarios {

    /** Impede a criação de instâncias. */
    private DadosUsuarios() {
    }

    /**
     * Cadastra os usuários de demonstração.
     *
     * <p>Deve ser chamado uma única vez sobre um serviço vazio: chamar de novo
     * faz o serviço recusar as matrículas repetidas.</p>
     *
     * @param servico serviço onde os usuários serão cadastrados
     * @throws biblioteca.servico.RegraNegocioException se alguma das matrículas
     *                                                  já estiver cadastrada
     */
    public static void carregar(ServicoUsuario servico) {
        servico.cadastrar("2024001", "Maria", "Sistemas de Informação", "maria@exemplo.com");
        servico.cadastrar("2024002", "João", "Sistemas de Informação", "joao@exemplo.com");
        servico.cadastrar("2024003", "Paula", "Engenharia Civil", "paula@exemplo.com");
        servico.cadastrar("2024004", "Lucas", "Setor de Secretaria", "lucas@exemplo.com");
    }
}
