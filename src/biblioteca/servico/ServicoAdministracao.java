package biblioteca.servico;

import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Exemplar.Situacao;
import biblioteca.modelo.IdentificacaoExemplar;
import biblioteca.modelo.TipoOperacao;
import biblioteca.modelo.Titulo;

import java.util.Objects;

/**
 * Situação dos exemplares (RF19), baixa (RF20) e operações do catálogo que entram no
 * histórico e no desfazer (RF21 e RF22).
 */
public class ServicoAdministracao {
    private final ServicoCatalogo catalogo;
    private final ServicoHistorico historico;

    public ServicoAdministracao(ServicoCatalogo catalogo, ServicoHistorico historico) {
        this.catalogo = Objects.requireNonNull(catalogo);
        this.historico = Objects.requireNonNull(historico);
    }

    public Exemplar consultarExemplar(String codigo) {
        return catalogo.obterExemplar(codigo);
    }

    /** Retorna o patrimônio do exemplar junto ao ISBN de seu título. */
    public IdentificacaoExemplar identificarExemplar(String codigo) {
        return IdentificacaoExemplar.de(catalogo.obterExemplar(codigo));
    }

    public void registrarPerda(String codigo) {
        marcar(codigo, Situacao.PERDIDO, TipoOperacao.EXEMPLAR_PERDIDO);
    }

    public void registrarDano(String codigo) {
        marcar(codigo, Situacao.DANIFICADO, TipoOperacao.EXEMPLAR_DANIFICADO);
    }

    public void registrarManutencao(String codigo) {
        marcar(codigo, Situacao.EM_MANUTENCAO, TipoOperacao.EXEMPLAR_EM_MANUTENCAO);
    }

    /** Só exemplar disponível pode ser marcado como perdido, danificado ou em manutenção. */
    private void marcar(String codigo, Situacao nova, TipoOperacao tipo) {
        Exemplar exemplar = catalogo.obterExemplar(codigo);
        if (exemplar.getSituacao() != Situacao.DISPONIVEL) {
            throw new RegraNegocioException("O exemplar " + exemplar.getCodigoPatrimonial()
                    + " está \"" + exemplar.getSituacao().getDescricao()
                    + "\". Só um exemplar disponível pode ser marcado.");
        }
        exemplar.setSituacao(nova);
        historico.registrarReversivel(tipo, chaveExemplar(exemplar.getCodigoPatrimonial()),
                "Disponível -> " + nova.getDescricao(),
                () -> exemplar.getSituacao() == nova,
                () -> exemplar.setSituacao(Situacao.DISPONIVEL));
    }

    /** Exemplar perdido, danificado ou em manutenção volta a ficar disponível. */
    public void registrarRetornoAoAcervo(String codigo) {
        Exemplar exemplar = catalogo.obterExemplar(codigo);
        Situacao anterior = exemplar.getSituacao();
        if (anterior != Situacao.PERDIDO && anterior != Situacao.DANIFICADO
                && anterior != Situacao.EM_MANUTENCAO) {
            throw new RegraNegocioException("Só volta ao acervo um exemplar perdido, danificado"
                    + " ou em manutenção. O exemplar " + exemplar.getCodigoPatrimonial()
                    + " está \"" + anterior.getDescricao() + "\".");
        }
        exemplar.setSituacao(Situacao.DISPONIVEL);
        historico.registrar(TipoOperacao.RETORNO_AO_ACERVO,
                chaveExemplar(exemplar.getCodigoPatrimonial()),
                anterior.getDescricao() + " -> Disponível");
    }

    /** Baixa definitiva: o exemplar continua cadastrado, mas não circula mais. */
    public void registrarBaixa(String codigo) {
        Exemplar exemplar = catalogo.obterExemplar(codigo);
        Situacao anterior = exemplar.getSituacao();
        switch (anterior) {
            case EMPRESTADO -> throw new RegraNegocioException(
                    "Não é possível dar baixa em um exemplar emprestado.");
            case RESERVADO -> throw new RegraNegocioException(
                    "Não é possível dar baixa em um exemplar separado para uma reserva.");
            case BAIXADO -> throw new RegraNegocioException("Este exemplar já foi baixado.");
            default -> exemplar.setSituacao(Situacao.BAIXADO);
        }
        historico.registrar(TipoOperacao.BAIXA_EXEMPLAR,
                chaveExemplar(exemplar.getCodigoPatrimonial()),
                anterior.getDescricao() + " -> Baixado");
    }

    public Titulo cadastrarTitulo(String isbn, DadosBibliograficos dados) {
        Titulo titulo = catalogo.cadastrarTitulo(isbn, dados);
        String id = titulo.getIsbn();
        historico.registrarReversivel(TipoOperacao.CADASTRO_TITULO, chaveTitulo(id),
                "Cadastro de " + titulo.getNomeCompleto(),
                () -> !titulo.temExemplares(),
                () -> catalogo.removerTitulo(id));
        return titulo;
    }

    public Exemplar cadastrarExemplar(String isbn, String codigo, EstadoConservacao estado) {
        Exemplar exemplar = catalogo.cadastrarExemplar(isbn, codigo, estado);
        String id = exemplar.getCodigoPatrimonial();
        historico.registrarReversivel(TipoOperacao.CADASTRO_EXEMPLAR, chaveExemplar(id),
                "Cadastro do exemplar no título " + exemplar.getTitulo().getIsbn(),
                () -> exemplar.getSituacao() == Situacao.DISPONIVEL,
                () -> catalogo.removerExemplar(id));
        return exemplar;
    }

    public DadosBibliograficos editarTitulo(String isbn, DadosBibliograficos novos) {
        Titulo titulo = catalogo.obterPorIsbn(isbn);
        String id = titulo.getIsbn();
        DadosBibliograficos anteriores = catalogo.editarTitulo(id, novos);
        if (!anteriores.equals(novos)) {
            historico.registrarReversivel(TipoOperacao.EDICAO_TITULO, chaveTitulo(id),
                    "\"" + anteriores.titulo() + "\" -> \"" + novos.titulo() + "\"",
                    () -> titulo.getDados().equals(novos),
                    () -> catalogo.editarTitulo(id, anteriores));
        }
        return anteriores;
    }

    public Titulo removerTitulo(String isbn) {
        Titulo titulo = catalogo.removerTitulo(isbn);
        historico.registrar(TipoOperacao.REMOCAO_TITULO, chaveTitulo(titulo.getIsbn()),
                "Título removido");
        return titulo;
    }

    public Titulo restaurarTitulo(String isbn) {
        Titulo titulo = catalogo.restaurarTitulo(isbn);
        historico.registrar(TipoOperacao.RESTAURACAO_TITULO, chaveTitulo(titulo.getIsbn()),
                "Título restaurado");
        return titulo;
    }

    /** Os módulos de empréstimo e reserva devem registrar suas operações com esta chave. */
    public static String chaveExemplar(String codigo) {
        return "EXEMPLAR:" + Exemplar.normalizarCodigo(codigo);
    }

    public static String chaveTitulo(String isbn) {
        return "TITULO:" + Titulo.normalizarIsbn(isbn);
    }
}
