package biblioteca.dados;

import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.servico.ServicoCatalogo;

import java.util.List;

/**
 * Dados fictícios do catálogo para demonstração e testes.
 *
 * <p>São os seis títulos ({@code 978-0001} a {@code 978-0006}) e os doze exemplares
 * ({@code PAT-0001} a {@code PAT-0012}) citados no README. Todos os exemplares começam
 * disponíveis, como espera o roteiro de demonstração.</p>
 */
public final class DadosCatalogo {

    /** Impede a criação de instâncias. */
    private DadosCatalogo() {
    }

    /**
     * Cadastra os títulos e exemplares de demonstração. Deve ser chamado uma única vez sobre um
     * catálogo vazio.
     *
     * @param servico serviço onde os dados serão cadastrados
     * @throws biblioteca.servico.RegraNegocioException se algum dos códigos já estiver cadastrado
     */
    public static void carregar(ServicoCatalogo servico) {
        servico.cadastrarTitulo("978-0001", new DadosBibliograficos("Dom Casmurro", "",
                "Machado de Assis", "Editora Aurora", 1899, "Literatura",
                List.of("romance", "clássico", "realismo")));
        servico.cadastrarTitulo("978-0002", new DadosBibliograficos("Estruturas de Dados",
                "Listas, filas e pilhas", "Marina Alcântara", "Editora Sertão", 2021, "Computação",
                List.of("java", "lista encadeada", "algoritmos")));
        servico.cadastrarTitulo("978-0003", new DadosBibliograficos("Clean Code Fictício", "",
                "Otávio Brandão", "Editora Sertão", 2019, "Computação",
                List.of("boas práticas", "refatoração")));
        servico.cadastrarTitulo("978-0004", new DadosBibliograficos("Cordel do Sertão", "",
                "Raimunda Tavares", "Litoral Livros", 2015, "Literatura",
                List.of("cordel", "poesia", "nordeste")));
        servico.cadastrarTitulo("978-0005", new DadosBibliograficos("Introdução à Libras", "",
                "Helena Prado", "Nordeste Acadêmico", 2020, "Educação",
                List.of("libras", "acessibilidade")));
        servico.cadastrarTitulo("978-0006", new DadosBibliograficos("Redes de Computadores",
                "Do cabo à nuvem", "Marina Alcântara", "Nordeste Acadêmico", 2023, "Computação",
                List.of("tcp/ip", "internet")));

        servico.cadastrarExemplar("978-0001", "PAT-0001", EstadoConservacao.BOM);
        servico.cadastrarExemplar("978-0001", "PAT-0002", EstadoConservacao.REGULAR);
        servico.cadastrarExemplar("978-0002", "PAT-0003", EstadoConservacao.NOVO);
        servico.cadastrarExemplar("978-0002", "PAT-0004", EstadoConservacao.BOM);
        servico.cadastrarExemplar("978-0003", "PAT-0005", EstadoConservacao.NOVO);
        servico.cadastrarExemplar("978-0004", "PAT-0006", EstadoConservacao.RUIM);
        servico.cadastrarExemplar("978-0004", "PAT-0007", EstadoConservacao.BOM);
        servico.cadastrarExemplar("978-0004", "PAT-0008", EstadoConservacao.BOM);
        servico.cadastrarExemplar("978-0005", "PAT-0009", EstadoConservacao.NOVO);
        servico.cadastrarExemplar("978-0005", "PAT-0010", EstadoConservacao.BOM);
        servico.cadastrarExemplar("978-0006", "PAT-0011", EstadoConservacao.NOVO);
        servico.cadastrarExemplar("978-0006", "PAT-0012", EstadoConservacao.REGULAR);
    }
}
