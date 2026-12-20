package biblioteca.modelo;

import java.math.BigDecimal;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Validacao;

/**
 * Usuário da biblioteca (aluno, professor ou servidor).
 *
 * <p><b>Invariantes:</b></p>
 * <ul>
 *   <li>A matrícula é obrigatória, alfanumérica (3 a 20 caracteres) e
 *       <b>imutável</b> depois da criação (RF04).</li>
 *   <li>Nome, curso/setor e contato nunca são nulos nem vazios.</li>
 *   <li>A situação nunca é nula.</li>
 * </ul>
 *
 * <p>A unicidade da matrícula entre usuários é garantida pelo
 * {@code ServicoUsuario}, que conhece todos os cadastros. Esta classe garante
 * apenas a validade dos próprios dados.</p>
 *
 * <p>Decisão de implementação: usuários nunca são excluídos, apenas
 * inativados, para preservar o histórico de empréstimos.</p>
 */
public class Usuario {

    private static final int MATRICULA_MIN = 3;
    private static final int MATRICULA_MAX = 20;

    private final String matricula;
    private String nome;
    private String cursoSetor;
    private String contato;
    private SituacaoUsuario situacao;
    private boolean bloqueado;
    private BigDecimal multaPendente = BigDecimal.ZERO;

    /**
     * Cria um usuário novo, ativo e sem bloqueio.
     *
     * @param matricula  identificador único (letras e números, 3 a 20 caracteres)
     * @param nome       nome completo
     * @param cursoSetor curso (alunos) ou setor (servidores)
     * @param contato    contato fictício (e-mail ou telefone)
     * @throws RegraNegocioException se algum dado for inválido
     */
    public Usuario(String matricula, String nome, String cursoSetor, String contato) {
        this.matricula = validarMatricula(matricula);
        this.nome = Validacao.textoObrigatorio(nome, "Nome");
        this.cursoSetor = Validacao.textoObrigatorio(cursoSetor, "Curso/Setor");
        this.contato = Validacao.textoObrigatorio(contato, "Contato");
        this.situacao = SituacaoUsuario.ATIVO;
        this.bloqueado = false;
    }

    /**
     * Valida e normaliza a matrícula.
     *
     * @param valor matrícula informada
     * @return matrícula sem espaços nas pontas
     * @throws RegraNegocioException se estiver vazia, com tamanho fora do
     *                               intervalo ou com caracteres especiais
     */
    private static String validarMatricula(String valor) {
        String m = Validacao.textoObrigatorio(valor, "Matrícula");
        if (m.length() < MATRICULA_MIN || m.length() > MATRICULA_MAX) {
            throw new RegraNegocioException("A matrícula deve ter entre "
                    + MATRICULA_MIN + " e " + MATRICULA_MAX + " caracteres.");
        }
        if (!m.matches("[A-Za-z0-9]+")) {
            throw new RegraNegocioException("A matrícula deve conter apenas letras e números.");
        }
        return m;
    }

    /**
     * Altera os dados cadastrais (RF04). A matrícula não pode ser alterada.
     *
     * <p>A operação é <b>atômica</b>: todos os dados são validados antes de
     * qualquer atribuição. Se um deles for inválido, nada é modificado.</p>
     *
     * @param novoNome       novo nome
     * @param novoCursoSetor novo curso ou setor
     * @param novoContato    novo contato
     * @throws RegraNegocioException se algum dado for vazio
     */
    public void editarDados(String novoNome, String novoCursoSetor, String novoContato) {
        String n = Validacao.textoObrigatorio(novoNome, "Nome");
        String c = Validacao.textoObrigatorio(novoCursoSetor, "Curso/Setor");
        String t = Validacao.textoObrigatorio(novoContato, "Contato");
        this.nome = n;
        this.cursoSetor = c;
        this.contato = t;
    }

    // ------------------------------------------------- situação e bloqueio

    /** Marca o usuário como ativo. */
    public void ativar() {
        this.situacao = SituacaoUsuario.ATIVO;
    }

    /** Marca o usuário como inativo (não é excluído, para preservar o histórico). */
    public void inativar() {
        this.situacao = SituacaoUsuario.INATIVO;
    }

    /** Aplica bloqueio ao usuário (por exemplo, multa pendente). */
    public void bloquear() {
        this.bloqueado = true;
    }

    /** Remove o bloqueio do usuário. */
    public void desbloquear() {
        this.bloqueado = false;
    }

    /** @return {@code true} se a situação cadastral é ATIVO */
    public boolean isAtivo() {
        return situacao == SituacaoUsuario.ATIVO;
    }

    /** @return {@code true} se o usuário está bloqueado */
    public boolean isBloqueado() {
        return bloqueado;
    }

    /**
     * Indica se o usuário pode realizar novo empréstimo ou retirar reserva
     * (RF09 e regras de negócio): precisa estar ativo e sem bloqueio.
     *
     * <p>O limite de empréstimos simultâneos <b>não</b> é verificado aqui,
     * pois depende dos empréstimos em andamento, de responsabilidade do
     * {@code ServicoEmprestimo}. Atrasos também ficam a cargo desse serviço.</p>
     *
     * @return {@code true} se ativo, sem bloqueio e sem multa pendente
     */
    public boolean podeEmprestar() {
        return isAtivo() && !bloqueado && multaPendente.signum() == 0;
    }

    /** @return soma das multas simuladas ainda não quitadas */
    public BigDecimal getMultaPendente() {
        return multaPendente;
    }

    /**
     * Soma uma multa simulada à dívida do usuário.
     *
     * @param valor valor a acrescentar; deve ser positivo
     */
    public void acrescentarMulta(BigDecimal valor) {
        multaPendente = multaPendente.add(valor);
    }

    /** Zera a multa pendente (quitação simulada). */
    public void quitarMulta() {
        multaPendente = BigDecimal.ZERO;
    }

    // ----------------------------------------------------------- getters

    /** @return matrícula (identificador único e imutável) */
    public String getMatricula() {
        return matricula;
    }

    /** @return nome completo */
    public String getNome() {
        return nome;
    }

    /** @return curso ou setor */
    public String getCursoSetor() {
        return cursoSetor;
    }

    /** @return contato fictício */
    public String getContato() {
        return contato;
    }

    /** @return situação cadastral */
    public SituacaoUsuario getSituacao() {
        return situacao;
    }

    // ------------------------------------------------- equals e toString

    /** Dois usuários são iguais se tiverem a mesma matrícula. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Usuario)) {
            return false;
        }
        return matricula.equals(((Usuario) o).matricula);
    }

    @Override
    public int hashCode() {
        return matricula.hashCode();
    }

    @Override
    public String toString() {
        return matricula + " | " + nome + " | " + cursoSetor + " | " + contato
                + " | " + situacao.getDescricao() + (bloqueado ? " | BLOQUEADO" : "");
    }
}
