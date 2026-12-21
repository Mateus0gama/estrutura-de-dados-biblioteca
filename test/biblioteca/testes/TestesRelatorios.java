package biblioteca.testes;

import biblioteca.dados.DadosCatalogo;
import biblioteca.modelo.Disponibilidade;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoFiltro;
import biblioteca.servico.ServicoIndicador;

/**
 * Testes dos indicadores e filtros do catálogo.
 */
public class TestesRelatorios {

    public static void main(String[] args) {

        Relogio relogio = new Relogio();

        ServicoCatalogo catalogo =
                new ServicoCatalogo(relogio);

        testarCatalogoVazio(catalogo);

        DadosCatalogo.carregar(catalogo);

        testarIndicadores(catalogo);
        testarFiltros(catalogo);

        System.out.println(
                "Todos os testes foram concluídos com sucesso!");
    }

    private static void testarCatalogoVazio(
            ServicoCatalogo catalogo) {

        ServicoIndicador indicador =
                new ServicoIndicador(catalogo);

        var resultado = indicador.calcular();

        verificar(resultado.titulosCadastrados() == 0,
                "O catálogo vazio não deve possuir títulos.");

        verificar(resultado.totalRegistros() == 0,
                "O catálogo vazio não deve possuir exemplares.");

        System.out.println("Teste de catálogo vazio: OK");
    }

    private static void testarIndicadores(
            ServicoCatalogo catalogo) {

        ServicoIndicador indicador =
                new ServicoIndicador(catalogo);

        var resultado = indicador.calcular();

        int totalEsperado = 0;
        int baixadosEsperados = 0;

        for (Titulo titulo : catalogo.listar()) {

            totalEsperado += Disponibilidade.de(titulo).total();

            baixadosEsperados += titulo.contar(
                    Exemplar.Situacao.BAIXADO);
        }

        verificar(
                resultado.titulosCadastrados()
                        == catalogo.quantidade(),
                "Quantidade de títulos incorreta.");

        verificar(
                resultado.totalExemplares()
                        == totalEsperado,
                "Quantidade de exemplares incorreta.");

        verificar(
                resultado.baixados() == baixadosEsperados,
                "Quantidade de baixados incorreta.");

        System.out.println("Teste de indicadores: OK");
    }

    private static void testarFiltros(
            ServicoCatalogo catalogo) {

        ServicoFiltro filtro =
                new ServicoFiltro(catalogo);

        for (Exemplar.Situacao situacao
                : Exemplar.Situacao.values()) {

            int esperado = 0;
            int encontrado = 0;

            for (Titulo titulo : catalogo.listar()) {
                esperado += titulo.contar(situacao);
            }

            for (Exemplar exemplar
                    : filtro.porSituacao(situacao)) {

                verificar(exemplar.getSituacao() == situacao,
                        "Exemplar com situação incorreta.");

                encontrado++;
            }

            verificar(encontrado == esperado,
                    "Quantidade incorreta para " + situacao);
        }

        for (Titulo titulo
                : filtro.porDisponibilidade(true)) {

            verificar(titulo.buscarExemplar(
                    Exemplar.Situacao.DISPONIVEL
            ).isPresent(), "Título sem exemplar disponível.");
        }

        for (Titulo titulo
                : filtro.porDisponibilidade(false)) {

            verificar(titulo.buscarExemplar(
                    Exemplar.Situacao.DISPONIVEL
            ).isEmpty(), "Título possui exemplar disponível.");
        }

        System.out.println("Teste de filtros: OK");
    }

    private static void verificar(
            boolean condicao, String mensagem) {

        if (!condicao) {
            throw new AssertionError(mensagem);
        }
    }
}