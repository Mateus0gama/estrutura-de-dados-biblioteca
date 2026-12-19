package biblioteca.modelo;

import biblioteca.servico.Validacao;

import java.util.ArrayList;
import java.util.List;

/**
 * Dados editáveis de um título, ou seja, tudo menos o ISBN (RF01 e RF04).
 *
 * <p>É um {@code record}, portanto <b>imutável</b>: editar um título significa trocar este
 * objeto por outro. O antigo fica intacto e pode ser guardado na pilha para desfazer a edição.</p>
 *
 * <p>O intervalo aceito para o ano depende da data do sistema, por isso é verificado no
 * {@code ServicoCatalogo}, que conhece o relógio.</p>
 *
 * @param titulo        título da obra (obrigatório)
 * @param subtitulo     subtítulo; texto vazio quando não houver
 * @param autor         autor (obrigatório)
 * @param editora       editora (obrigatória)
 * @param ano           ano de publicação
 * @param categoria     categoria (obrigatória)
 * @param palavrasChave palavras-chave; pode ser uma lista vazia
 */
public record DadosBibliograficos(String titulo, String subtitulo, String autor, String editora,
                                  int ano, String categoria, List<String> palavrasChave) {

    /**
     * Valida e padroniza os dados recebidos.
     *
     * @throws biblioteca.servico.RegraNegocioException se faltar um campo obrigatório
     */
    public DadosBibliograficos {
        titulo = Validacao.textoObrigatorio(titulo, "Título");
        subtitulo = subtitulo == null ? "" : subtitulo.trim();
        autor = Validacao.textoObrigatorio(autor, "Autor");
        editora = Validacao.textoObrigatorio(editora, "Editora");
        categoria = Validacao.textoObrigatorio(categoria, "Categoria");

        List<String> palavras = new ArrayList<>();
        if (palavrasChave != null) {
            for (String palavra : palavrasChave) {
                if (palavra != null && !palavra.isBlank()) {
                    palavras.add(palavra.trim());
                }
            }
        }
        palavrasChave = List.copyOf(palavras);
    }
}
