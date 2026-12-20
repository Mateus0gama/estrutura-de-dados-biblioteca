package biblioteca.servico;

import biblioteca.estruturas.ListaDuplamenteEncadeada;
import biblioteca.modelo.Emprestimo;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.modelo.TipoOperacao;
import biblioteca.modelo.Usuario;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Serviço de empréstimos (RF08 a RF12, RF18 e a parte de multas de RF11).
 *
 * <p><b>Regras de elegibilidade</b> (valem para emprestar, renovar e retirar reserva):</p>
 * <ul>
 *   <li>o usuário precisa estar ativo e sem bloqueio manual;</li>
 *   <li>não pode ter multa pendente;</li>
 *   <li>não pode ter empréstimo em atraso;</li>
 *   <li>não pode ter atingido o limite de empréstimos simultâneos da política.</li>
 * </ul>
 * <p>As três primeiras regras também são aplicadas às reservas, pois este serviço as
 * registra no {@link ServicoReserva} na criação.</p>
 *
 * <p><b>Estrutura:</b> os empréstimos são guardados em uma {@link ListaDuplamenteEncadeada}, em ordem
 * de criação. Um empréstimo nunca é removido, nem depois da devolução, para preservar o histórico.</p>
 */
public class ServicoEmprestimo {

    /** Quantas vezes um mesmo empréstimo pode ser renovado. */
    public static final int MAX_RENOVACOES = 1;

    private final ServicoCatalogo catalogo;
    private final ServicoUsuario usuarios;
    private final ServicoReserva reservas;
    private final ServicoHistorico historico;
    private final Relogio relogio;
    private final PoliticaBiblioteca politica;
    private final ListaDuplamenteEncadeada<Emprestimo> movimentacoes = new ListaDuplamenteEncadeada<>();

    private int proximoId = 1;

    /**
     * @param catalogo catálogo, para localizar e alterar exemplares
     * @param usuarios cadastro de usuários
     * @param reservas serviço de reservas, que passa a usar as mesmas regras de elegibilidade
     * @param historico registro das operações
     * @param relogio relógio do sistema
     * @param politica limite, multa, prazos
     */
    public ServicoEmprestimo(ServicoCatalogo catalogo, ServicoUsuario usuarios, ServicoReserva reservas,
                             ServicoHistorico historico, Relogio relogio, PoliticaBiblioteca politica) {
        this.catalogo = Objects.requireNonNull(catalogo);
        this.usuarios = Objects.requireNonNull(usuarios);
        this.reservas = Objects.requireNonNull(reservas);
        this.historico = Objects.requireNonNull(historico);
        this.relogio = Objects.requireNonNull(relogio);
        this.politica = Objects.requireNonNull(politica);
        this.reservas.configurarRegras(this::podeReceberReserva, politica.prazoRetiradaReservaDias());
    }

    // ------------------------------------------------------------------ operações

    /**
     * Empresta um exemplar disponível (RF08, RF09).
     *
     * @param matricula usuário que retira
     * @param codigoPatrimonial exemplar a emprestar
     * @return empréstimo registrado
     * @throws RegraNegocioException se o usuário não puder emprestar ou o exemplar não estiver disponível
     */
    public Emprestimo emprestar(String matricula, String codigoPatrimonial) {
        reservas.expirarTodasReservasVencidas();
        Usuario usuario = usuarios.obterPorMatricula(matricula);
        validarElegibilidade(usuario);

        Exemplar exemplar = catalogo.obterExemplar(codigoPatrimonial);
        if (exemplar.getSituacao() == Exemplar.Situacao.RESERVADO) {
            throw new RegraNegocioException("O exemplar " + exemplar.getCodigoPatrimonial()
                    + " está separado para outra reserva.");
        }
        if (exemplar.getSituacao() != Exemplar.Situacao.DISPONIVEL) {
            throw new RegraNegocioException("O exemplar " + exemplar.getCodigoPatrimonial()
                    + " não está disponível (situação: " + exemplar.getSituacao().getDescricao() + ").");
        }

        exemplar.setSituacao(Exemplar.Situacao.EMPRESTADO);
        return abrirEmprestimo(usuario, exemplar);
    }

    /**
     * Retira o exemplar separado para uma reserva atendida (RF14). A reserva precisa estar dentro do prazo.
     *
     * @param matricula usuário que possui a reserva
     * @param isbn título reservado
     * @return empréstimo registrado
     * @throws RegraNegocioException se não houver reserva atendida ou se o usuário não puder emprestar
     */
    public Emprestimo retirarReserva(String matricula, String isbn) {
        reservas.expirarTodasReservasVencidas();
        Usuario usuario = usuarios.obterPorMatricula(matricula);
        Reserva reserva = reservas.obterAtendidaPara(matricula, isbn)
                .orElseThrow(() -> new RegraNegocioException(
                        "Não há exemplar reservado para " + matricula + " deste título, dentro do prazo."));
        validarElegibilidade(usuario);

        Exemplar exemplar = catalogo.obterExemplar(reserva.getCodigoExemplar());
        exemplar.setSituacao(Exemplar.Situacao.EMPRESTADO);
        reservas.concluirRetirada(reserva);
        return abrirEmprestimo(usuario, exemplar);
    }

    /**
     * Renova um empréstimo ativo (RF12). Só é permitido se o usuário estiver apto, se o empréstimo não
     * estiver atrasado, se não tiver atingido o limite de renovações e se não houver reserva para o título.
     *
     * @param matricula usuário do empréstimo
     * @param codigoPatrimonial exemplar emprestado
     * @return empréstimo renovado, com a nova data prevista
     * @throws RegraNegocioException se alguma condição não for atendida
     */
    public Emprestimo renovar(String matricula, String codigoPatrimonial) {
        reservas.expirarTodasReservasVencidas();
        Usuario usuario = usuarios.obterPorMatricula(matricula);
        if (!usuario.isAtivo()) {
            throw new RegraNegocioException("Usuário inativo não pode renovar empréstimos.");
        }
        if (usuario.isBloqueado() || usuario.getMultaPendente().signum() > 0) {
            throw new RegraNegocioException("Usuário bloqueado ou com multa pendente não pode renovar.");
        }

        Emprestimo emprestimo = emprestimoAtivo(codigoPatrimonial)
                .orElseThrow(() -> new RegraNegocioException(
                        "O exemplar " + codigoPatrimonial + " não está emprestado."));
        if (!emprestimo.getMatricula().equals(matricula)) {
            throw new RegraNegocioException("O exemplar " + codigoPatrimonial + " está emprestado a outro usuário.");
        }
        if (emprestimo.estaAtrasadoEm(relogio.hoje())) {
            throw new RegraNegocioException("Empréstimo em atraso não pode ser renovado. Devolva e quite a multa.");
        }
        if (emprestimo.getRenovacoes() >= MAX_RENOVACOES) {
            throw new RegraNegocioException("Limite de " + MAX_RENOVACOES + " renovação(ões) atingido.");
        }
        if (reservas.temReservaAtivaPara(emprestimo.getIsbn())) {
            throw new RegraNegocioException("Renovação negada: há reserva pendente para o título "
                    + emprestimo.getIsbn() + ".");
        }

        emprestimo.setDataPrevista(emprestimo.getDataPrevista().plusDays(politica.diasRenovacao()));
        emprestimo.registrarRenovacao();
        historico.registrar(TipoOperacao.RENOVACAO, ServicoAdministracao.chaveExemplar(codigoPatrimonial),
                "Renovação do exemplar " + codigoPatrimonial + " para " + matricula
                        + ". Nova data prevista: " + emprestimo.getDataPrevista());
        return emprestimo;
    }

    /**
     * Registra a devolução (RF10, RF11). Se houver atraso, soma a multa simulada à dívida do usuário.
     * Depois, o exemplar volta ao acervo e é oferecido ao próximo da fila de reservas.
     *
     * @param codigoPatrimonial exemplar devolvido
     * @return multa cobrada nesta devolução (zero se foi no prazo)
     * @throws RegraNegocioException se o exemplar não estiver emprestado
     */
    public BigDecimal devolver(String codigoPatrimonial) {
        reservas.expirarTodasReservasVencidas();
        Exemplar exemplar = catalogo.obterExemplar(codigoPatrimonial);
        if (exemplar.getSituacao() != Exemplar.Situacao.EMPRESTADO) {
            throw new RegraNegocioException("O exemplar " + codigoPatrimonial + " não está emprestado.");
        }
        Emprestimo emprestimo = emprestimoAtivo(codigoPatrimonial)
                .orElseThrow(() -> new RegraNegocioException(
                        "Não há empréstimo ativo para o exemplar " + codigoPatrimonial + "."));

        LocalDate hoje = relogio.hoje();
        long diasAtraso = Math.max(0, ChronoUnit.DAYS.between(emprestimo.getDataPrevista(), hoje));
        BigDecimal multa = BigDecimal.valueOf(politica.multaDiaria())
                .multiply(BigDecimal.valueOf(diasAtraso))
                .setScale(2, RoundingMode.HALF_UP);

        emprestimo.registrarDevolucao(hoje, multa);
        if (multa.signum() > 0) {
            usuarios.obterPorMatricula(emprestimo.getMatricula()).acrescentarMulta(multa);
        }

        exemplar.setSituacao(Exemplar.Situacao.DISPONIVEL);
        reservas.atenderProximaReserva(emprestimo.getIsbn(), exemplar);

        String complemento = diasAtraso > 0
                ? " com " + diasAtraso + " dia(s) de atraso; multa " + moeda(multa)
                : " no prazo";
        historico.registrar(TipoOperacao.DEVOLUCAO, ServicoAdministracao.chaveExemplar(codigoPatrimonial),
                "Devolução do exemplar " + codigoPatrimonial + " por " + emprestimo.getMatricula() + complemento);
        return multa;
    }

    /**
     * Quita (simula o pagamento de) a multa pendente de um usuário.
     *
     * @param matricula usuário que paga
     * @throws RegraNegocioException se não houver multa pendente
     */
    public void quitarMulta(String matricula) {
        Usuario usuario = usuarios.obterPorMatricula(matricula);
        BigDecimal valor = usuario.getMultaPendente();
        if (valor.signum() == 0) {
            throw new RegraNegocioException("O usuário " + matricula + " não possui multa pendente.");
        }
        usuario.quitarMulta();
        historico.registrar(TipoOperacao.PAGAMENTO_MULTA, "USUARIO:" + matricula,
                "Pagamento simulado de multa de " + moeda(valor) + " por " + matricula);
    }

    /**
     * Valor da multa pendente de um usuário.
     *
     * @param matricula usuário consultado
     * @return saldo devedor, zero se não houver
     */
    public BigDecimal consultarMulta(String matricula) {
        return usuarios.obterPorMatricula(matricula).getMultaPendente();
    }

    // ------------------------------------------------------------------ consultas (RF18)

    /**
     * Empréstimos ativos de um usuário, do mais recente ao mais antigo.
     *
     * @param matricula usuário consultado
     * @return empréstimos sem devolução
     */
    public List<Emprestimo> emprestimosAtivos(String matricula) {
        List<Emprestimo> resultado = new ArrayList<>();
        for (Emprestimo e : movimentacoes.doFimAoInicio()) {
            if (e.getMatricula().equals(matricula) && e.estaAtivo()) {
                resultado.add(e);
            }
        }
        return resultado;
    }

    /**
     * Histórico completo de empréstimos de um usuário (ativos e devolvidos), do mais recente ao mais antigo.
     *
     * @param matricula usuário consultado
     * @return todos os empréstimos do usuário
     */
    public List<Emprestimo> historicoDoUsuario(String matricula) {
        List<Emprestimo> resultado = new ArrayList<>();
        for (Emprestimo e : movimentacoes.doFimAoInicio()) {
            if (e.getMatricula().equals(matricula)) {
                resultado.add(e);
            }
        }
        return resultado;
    }

    /**
     * Empréstimos ativos cujo prazo já passou, de todos os usuários.
     *
     * @return empréstimos em atraso na data atual
     */
    public List<Emprestimo> emprestimosAtrasados() {
        LocalDate hoje = relogio.hoje();
        List<Emprestimo> resultado = new ArrayList<>();
        for (Emprestimo e : movimentacoes) {
            if (e.estaAtrasadoEm(hoje)) {
                resultado.add(e);
            }
        }
        return resultado;
    }

    /**
     * Indica se um empréstimo está em atraso na data do sistema (e não na data real do computador).
     *
     * @param emprestimo empréstimo verificado
     * @return {@code true} se ativo e com prazo vencido
     */
    public boolean estaAtrasado(Emprestimo emprestimo) {
        return emprestimo.estaAtrasadoEm(relogio.hoje());
    }

    /**
     * Acesso à lista de movimentações, usado pelos relatórios.
     *
     * @return lista de todos os empréstimos já registrados
     */
    public ListaDuplamenteEncadeada<Emprestimo> getMovimentacoes() {
        return movimentacoes;
    }

    // ------------------------------------------------------------------ regras internas

    /**
     * Verifica todas as condições para um usuário retirar um exemplar. Cada violação
     * gera uma mensagem específica.
     */
    private void validarElegibilidade(Usuario usuario) {
        if (!usuario.isAtivo()) {
            throw new RegraNegocioException("Usuário inativo não pode realizar empréstimos.");
        }
        if (usuario.isBloqueado()) {
            throw new RegraNegocioException("Usuário bloqueado não pode realizar empréstimos.");
        }
        if (usuario.getMultaPendente().signum() > 0) {
            throw new RegraNegocioException("Usuário com multa pendente de "
                    + moeda(usuario.getMultaPendente()) + " não pode realizar empréstimos.");
        }
        if (temAtraso(usuario.getMatricula())) {
            throw new RegraNegocioException("Usuário com empréstimo em atraso não pode realizar empréstimos.");
        }
        int ativos = emprestimosAtivos(usuario.getMatricula()).size();
        if (ativos >= politica.limiteEmprestimos()) {
            throw new RegraNegocioException("Limite de " + politica.limiteEmprestimos()
                    + " empréstimos simultâneos atingido.");
        }
    }

    /**
     * Regra usada pelo {@link ServicoReserva}: as mesmas condições de empréstimo, sem a checagem de limite,
     * porque uma reserva não ocupa um lugar no limite até ser retirada.
     */
    private boolean podeReceberReserva(Usuario usuario) {
        return usuario.podeEmprestar() && !temAtraso(usuario.getMatricula());
    }

    private boolean temAtraso(String matricula) {
        LocalDate hoje = relogio.hoje();
        for (Emprestimo e : movimentacoes) {
            if (e.getMatricula().equals(matricula) && e.estaAtrasadoEm(hoje)) {
                return true;
            }
        }
        return false;
    }

    private Optional<Emprestimo> emprestimoAtivo(String codigoPatrimonial) {
        String codigo = Exemplar.normalizarCodigo(codigoPatrimonial);
        return movimentacoes.buscar(e -> e.estaAtivo() && e.getPatrimonio().equals(codigo));
    }

    private Emprestimo abrirEmprestimo(Usuario usuario, Exemplar exemplar) {
        LocalDate hoje = relogio.hoje();
        Emprestimo emprestimo = new Emprestimo(proximoId++, usuario.getMatricula(),
                exemplar.getCodigoPatrimonial(), exemplar.getTitulo().getIsbn(),
                hoje, hoje.plusDays(politica.prazoEmprestimoDias()));
        movimentacoes.inserirNoFim(emprestimo);
        historico.registrar(TipoOperacao.EMPRESTIMO, ServicoAdministracao.chaveExemplar(exemplar.getCodigoPatrimonial()),
                "Empréstimo do exemplar " + exemplar.getCodigoPatrimonial() + " para " + usuario.getMatricula()
                        + ". Devolver até " + emprestimo.getDataPrevista());
        return emprestimo;
    }

    private static String moeda(BigDecimal valor) {
        return "R$ " + valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
