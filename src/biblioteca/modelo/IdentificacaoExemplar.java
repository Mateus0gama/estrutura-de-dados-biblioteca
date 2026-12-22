package biblioteca.modelo;

import biblioteca.servico.Validacao;

/**
 * Identificação de um exemplar físico no catálogo.
 *
 * <p>O patrimônio identifica uma cópia específica; o ISBN identifica o título ao qual
 * essa cópia pertence.</p>
 *
 * @param codigoPatrimonial identificador único do exemplar
 * @param isbn identificador do título associado ao exemplar
 */
public record IdentificacaoExemplar(String codigoPatrimonial, String isbn) {

    public IdentificacaoExemplar {
        codigoPatrimonial = Exemplar.normalizarCodigo(codigoPatrimonial);
        isbn = Validacao.textoObrigatorio(isbn, "ISBN");
        Titulo.normalizarIsbn(isbn);
    }

    /** Cria a identificação a partir do exemplar e do título já cadastrados. */
    public static IdentificacaoExemplar de(Exemplar exemplar) {
        if (exemplar == null) {
            throw new IllegalArgumentException("O exemplar não pode ser nulo.");
        }
        return new IdentificacaoExemplar(exemplar.getCodigoPatrimonial(), exemplar.getTitulo().getIsbn());
    }

    @Override
    public String toString() {
        return "Patrimônio: " + codigoPatrimonial + " | ISBN: " + isbn;
    }
}