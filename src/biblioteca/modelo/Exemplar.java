package biblioteca.modelo;

import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Validacao;

import java.util.Locale;

/**
 * Exemplar físico de um {@link Titulo} (RF02).
 *
 * <p><b>Invariantes:</b></p>
 * <ul>
 *   <li>o código patrimonial é obrigatório e nunca muda;</li>
 *   <li>cada exemplar pertence a um título e começa como {@link Situacao#DISPONIVEL};</li>
 *   <li>a situação só muda por {@link #setSituacao}, que recusa transições inválidas.</li>
 * </ul>
 */
public class Exemplar {

    /** Situação do exemplar na circulação, com as regras de mudança de uma para outra. */
    public enum Situacao {
        /** Na estante, livre para empréstimo. */
        DISPONIVEL("Disponível"),
        /** Com um usuário. */
        EMPRESTADO("Emprestado"),
        /** Separado para o usuário da vez na fila de reservas. */
        RESERVADO("Reservado"),
        /** Em reparo. */
        EM_MANUTENCAO("Em manutenção"),
        /** Não localizado. */
        PERDIDO("Perdido"),
        /** Danificado. */
        DANIFICADO("Danificado"),
        /** Retirado do acervo em definitivo; o registro é mantido como histórico. */
        BAIXADO("Baixado");

        /** Texto mostrado ao usuário. */
        private final String descricao;

        Situacao(String descricao) {
            this.descricao = descricao;
        }

        /** @return nome amigável para exibição nos menus e relatórios */
        public String getDescricao() {
            return descricao;
        }

        /**
         * Verifica se a mudança de situação é permitida, conforme a máquina de estados do projeto:
         * <ul>
         *   <li>disponível: pode ir para qualquer outra situação;</li>
         *   <li>emprestado: só sai pela devolução, para disponível ou reservado. Por isso não
         *       pode receber baixa (RF20), nem passando antes por outra situação;</li>
         *   <li>reservado: é retirado (emprestado), volta a ficar disponível ou passa para o
         *       próximo da fila (continua reservado);</li>
         *   <li>perdido, danificado ou em manutenção: volta ao acervo ou recebe baixa;</li>
         *   <li>baixado: é definitivo, não muda mais.</li>
         * </ul>
         *
         * @param nova situação desejada
         * @return {@code true} se a transição for válida
         */
        public boolean podeMudarPara(Situacao nova) {
            if (nova == null) {
                return false;
            }
            return switch (this) {
                case DISPONIVEL -> nova != DISPONIVEL;
                case EMPRESTADO -> nova == DISPONIVEL || nova == RESERVADO;
                case RESERVADO -> nova == EMPRESTADO || nova == DISPONIVEL || nova == RESERVADO;
                case PERDIDO, DANIFICADO, EM_MANUTENCAO ->
                        nova == DISPONIVEL || nova == RESERVADO || nova == BAIXADO;
                case BAIXADO -> false;
            };
        }
    }

    /** Identificador único, sem espaços nas pontas e em maiúsculas. */
    private final String codigoPatrimonial;
    /** Obra à qual o exemplar pertence. */
    private final Titulo titulo;
    /** Estado físico informado no cadastro. */
    private final EstadoConservacao estadoConservacao;
    /** Situação atual na circulação. */
    private Situacao situacao = Situacao.DISPONIVEL;

    /**
     * Cria um exemplar disponível. Para cadastrá-lo no sistema, use
     * {@code ServicoCatalogo.cadastrarExemplar}, que garante o código único.
     *
     * @param codigoPatrimonial código patrimonial
     * @param titulo            título ao qual o exemplar pertence
     * @param estadoConservacao estado físico
     * @throws RegraNegocioException se algum dado estiver ausente
     */
    public Exemplar(String codigoPatrimonial, Titulo titulo, EstadoConservacao estadoConservacao) {
        if (titulo == null || estadoConservacao == null) {
            throw new RegraNegocioException("Informe o título e o estado de conservação do exemplar.");
        }
        this.codigoPatrimonial = normalizarCodigo(codigoPatrimonial);
        this.titulo = titulo;
        this.estadoConservacao = estadoConservacao;
    }

    /**
     * Padroniza o código, para que "pat-01" e "PAT-01" sejam o mesmo exemplar.
     *
     * @param codigo código digitado
     * @return código sem espaços nas pontas e em maiúsculas
     * @throws RegraNegocioException se o código estiver vazio
     */
    public static String normalizarCodigo(String codigo) {
        return Validacao.textoObrigatorio(codigo, "Código patrimonial")
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\p{Pd}", "-");
    }

    /** Chave de comparação que ignora espaços e traços digitados no patrimônio. */
    public static String chaveCodigo(String codigo) {
        return normalizarCodigo(codigo).replaceAll("[\\s-]", "");
    }

    /**
     * Muda a situação do exemplar, respeitando {@link Situacao#podeMudarPara}.
     *
     * @param nova nova situação
     * @throws RegraNegocioException se a transição não for permitida
     */
    public void setSituacao(Situacao nova) {
        if (!situacao.podeMudarPara(nova)) {
            throw new RegraNegocioException("O exemplar " + codigoPatrimonial + " está como \""
                    + situacao.getDescricao() + "\" e não pode passar para \""
                    + (nova == null ? "(vazia)" : nova.getDescricao()) + "\".");
        }
        situacao = nova;
    }

    /** @return código patrimonial único */
    public String getCodigoPatrimonial() {
        return codigoPatrimonial;
    }

    /** @return título ao qual o exemplar pertence */
    public Titulo getTitulo() {
        return titulo;
    }

    /** @return estado físico informado no cadastro */
    public EstadoConservacao getEstadoConservacao() {
        return estadoConservacao;
    }

    /** @return situação atual na circulação */
    public Situacao getSituacao() {
        return situacao;
    }

    @Override
    public String toString() {
        return codigoPatrimonial + " | conservação: " + estadoConservacao.getDescricao()
                + " | " + situacao.getDescricao();
    }
}
