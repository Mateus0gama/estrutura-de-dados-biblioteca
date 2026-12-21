package biblioteca.servico;

import biblioteca.estruturas.Fila;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.modelo.Usuario;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Serviço de reservas (RF13 a RF17).
 *
 * <p>Uma reserva passa por duas fases:</p>
 * <ol>
 *   <li><b>Fila</b>: enquanto nenhum exemplar está livre, a reserva espera na {@link Fila} do título,
 *       com situação {@link Reserva.Situacao#PENDENTE}.</li>
 *   <li><b>Aguardando retirada</b>: quando um exemplar é devolvido, ele é separado para o primeiro
 *       elegível da fila. A reserva fica {@link Reserva.Situacao#ATENDIDA}, com o código do exemplar
 *       e um prazo para retirada. Nesse ponto, ela sai da fila e passa a ser controlada pela lista
 *       {@code aguardandoRetirada}.</li>
 * </ol>
 *
 * <p>Se o prazo de retirada vencer, a reserva expira e o exemplar é oferecido ao próximo da fila.
 * A retirada em si é feita pelo {@code ServicoEmprestimo}, que chama {@link #concluirRetirada(Reserva)}.</p>
 */
public class ServicoReserva {

    /** Prazo padrão de retirada, em dias, usado se nenhuma política for informada. */
    private static final int PRAZO_RETIRADA_PADRAO = 2;

    private final ServicoCatalogo catalogo;
    private final ServicoUsuario servicoUsuario;
    private final Relogio relogio;
    private final Map<String, Fila<Reserva>> filasPorIsbn;
    private final List<Reserva> aguardandoRetirada = new ArrayList<>();

    private Predicate<Usuario> elegivel = Usuario::podeEmprestar;
    private int prazoRetiradaDias = PRAZO_RETIRADA_PADRAO;
    private int proximoId = 1;

    public ServicoReserva(ServicoCatalogo catalogo, ServicoUsuario servicoUsuario, Relogio relogio) {
        this.catalogo = catalogo;
        this.servicoUsuario = servicoUsuario;
        this.relogio = relogio;
        this.filasPorIsbn = new LinkedHashMap<>();
    }

    /**
     * Define as regras que o serviço de empréstimo aplica às reservas. O {@code ServicoEmprestimo}
     * chama este método na criação, para que reservas e empréstimos usem o mesmo critério de elegibilidade
     * e o mesmo prazo de retirada da política.
     *
     * @param elegivel verifica se o usuário pode retirar um exemplar reservado
     * @param prazoRetiradaDias dias para retirar um exemplar separado; deve ser positivo
     */
    public void configurarRegras(Predicate<Usuario> elegivel, int prazoRetiradaDias) {
        this.elegivel = elegivel;
        this.prazoRetiradaDias = prazoRetiradaDias;
    }

    /**
     * Cria uma reserva. Se já houver exemplar disponível, a reserva é atendida na hora
     * (situação {@code ATENDIDA}, com o exemplar separado). Caso contrário, entra na fila do título.
     *
     * @param matricula usuário que reserva
     * @param isbn título reservado
     * @return reserva criada
     * @throws RegraNegocioException se o usuário não puder reservar
     */
    public Reserva reservar(String matricula, String isbn) {
        var usuario = servicoUsuario.obterPorMatricula(matricula);
        if (!elegivel.test(usuario)) {
            throw new RegraNegocioException("Usuário não pode realizar empréstimos no momento.");
        }

        var exemplarDisponivel = catalogo.buscarExemplarDisponivel(isbn);

        int id = proximoId++;
        LocalDate dataReserva = relogio.hoje();
        LocalDate dataLimite = dataReserva.plusDays(prazoRetiradaDias);

        Reserva reserva = new Reserva(id, matricula, isbn, dataReserva, dataLimite);

        if (exemplarDisponivel.isPresent()) {
            Exemplar exemplar = exemplarDisponivel.get();
            exemplar.setSituacao(Exemplar.Situacao.RESERVADO);
            reserva.atenderComExemplar(exemplar.getCodigoPatrimonial(), dataLimite);
            aguardandoRetirada.add(reserva);
        } else {
            filasPorIsbn.computeIfAbsent(isbn, k -> new Fila<>()).enfileirar(reserva);
        }

        return reserva;
    }

    /**
     * Devolvido um exemplar, separa-o para o primeiro elegível da fila. Reservas de usuários
     * inelegíveis são canceladas e saem da fila. Nada acontece se a fila estiver vazia.
     *
     * @param isbn título do exemplar devolvido
     * @param exemplar exemplar que voltou ao acervo, já com situação {@code DISPONIVEL}
     */
    public void atenderProximaReserva(String isbn, Exemplar exemplar) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null || fila.estaVazia()) {
            return;
        }

        expirarReservasVencidas(isbn);

        while (!fila.estaVazia()) {
            Reserva proxima = fila.desenfileirar();
            if (!proxima.estaPendente()) {
                continue;
            }
            var usuario = servicoUsuario.obterPorMatricula(proxima.getMatricula());
            if (!elegivel.test(usuario)) {
                proxima.cancelar();
                continue;
            }
            proxima.atenderComExemplar(exemplar.getCodigoPatrimonial(),
                    relogio.hoje().plusDays(prazoRetiradaDias));
            exemplar.setSituacao(Exemplar.Situacao.RESERVADO);
            aguardandoRetirada.add(proxima);
            return;
        }
    }

    /**
     * Cancela a reserva ativa de um usuário para um título. Vale tanto para reservas na fila
     * quanto para reservas já atendidas. Neste último caso, o exemplar volta ao acervo e é oferecido
     * ao próximo da fila.
     *
     * @param isbn título reservado
     * @param matricula usuário da reserva
     * @return {@code true} se uma reserva ativa foi cancelada
     */
    public boolean cancelarReserva(String isbn, String matricula) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila != null) {
            for (Reserva r : fila) {
                if (r.estaPendente() && r.getMatricula().equals(matricula)) {
                    r.cancelar();
                    return fila.remover(item -> item == r);
                }
            }
        }

        Optional<Reserva> atendida = obterAtendidaPara(matricula, isbn);
        if (atendida.isPresent()) {
            Reserva r = atendida.get();
            r.cancelar();
            aguardandoRetirada.remove(r);
            liberarExemplar(isbn, r.getCodigoExemplar());
            return true;
        }
        return false;
    }

    /**
     * Posição do usuário na fila pendente do título.
     *
     * @return posição começando em 1, ou {@code -1} se não estiver na fila
     */
    public int posicaoNaFila(String isbn, String matricula) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null) {
            return -1;
        }
        return fila.posicaoDe(r -> r.estaPendente() && r.getMatricula().equals(matricula));
    }

    /**
     * Reservas de um usuário, na fila ou aguardando retirada.
     *
     * @param matricula usuário consultado
     * @return reservas do usuário em situação ativa
     */
    public List<Reserva> consultarReservasPorUsuario(String matricula) {
        List<Reserva> resultado = new ArrayList<>();
        for (Fila<Reserva> fila : filasPorIsbn.values()) {
            for (Reserva r : fila) {
                if (r.getMatricula().equals(matricula)) {
                    resultado.add(r);
                }
            }
        }
        for (Reserva r : aguardandoRetirada) {
            if (r.getMatricula().equals(matricula)) {
                resultado.add(r);
            }
        }
        return resultado;
    }

    /**
     * Expira as reservas de um título cujo prazo já passou: as da fila e as já atendidas que
     * não foram retiradas. Os exemplares não retirados voltam ao acervo e são oferecidos ao próximo da fila.
     *
     * @param isbn título a verificar
     * @return quantidade de reservas expiradas
     */
    public int expirarReservasVencidas(String isbn) {
        LocalDate hoje = relogio.hoje();
        int expiradas = 0;

        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila != null && !fila.estaVazia()) {
            List<Reserva> vencidasNaFila = new ArrayList<>();
            for (Reserva r : fila) {
                if (r.estaPendente() && hoje.isAfter(r.getDataLimite())) {
                    vencidasNaFila.add(r);
                }
            }
            for (Reserva r : vencidasNaFila) {
                r.expirar();
                if (fila.remover(item -> item == r)) {
                    expiradas++;
                }
            }
        }

        List<Reserva> naoRetiradas = new ArrayList<>();
        for (Reserva r : aguardandoRetirada) {
            if (r.getIsbn().equals(isbn) && hoje.isAfter(r.getDataLimite())) {
                naoRetiradas.add(r);
            }
        }
        // Remova todo o lote antes de oferecer exemplares novamente à fila.
        // Assim uma nova verificação não libera o mesmo exemplar duas vezes.
        aguardandoRetirada.removeAll(naoRetiradas);
        for (Reserva r : naoRetiradas) {
            r.expirar();
            liberarExemplar(isbn, r.getCodigoExemplar());
            expiradas++;
        }
        return expiradas;
    }

    /**
     * Expira as reservas vencidas de todos os títulos com movimento de reserva.
     *
     * @return quantidade total de reservas expiradas
     */
    public int expirarTodasReservasVencidas() {
        Set<String> isbns = new LinkedHashSet<>(filasPorIsbn.keySet());
        for (Reserva r : aguardandoRetirada) {
            isbns.add(r.getIsbn());
        }
        int total = 0;
        for (String isbn : isbns) {
            total += expirarReservasVencidas(isbn);
        }
        return total;
    }

    /**
     * Indica se o título tem reserva ativa, ou seja, na fila ou aguardando retirada.
     * Usado pelo empréstimo para negar renovações.
     *
     * @param isbn título verificado
     * @return {@code true} se houver reserva pendente ou atendida ainda não retirada
     */
    public boolean temReservaAtivaPara(String isbn) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila != null && !fila.estaVazia()) {
            return true;
        }
        for (Reserva r : aguardandoRetirada) {
            if (r.getIsbn().equals(isbn)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reserva atendida, aguardando retirada, que o usuário tem para um título.
     *
     * @param matricula usuário
     * @param isbn título
     * @return reserva atendida, se existir
     */
    public Optional<Reserva> obterAtendidaPara(String matricula, String isbn) {
        for (Reserva r : aguardandoRetirada) {
            if (r.getMatricula().equals(matricula) && r.getIsbn().equals(isbn)
                    && r.getSituacao() == Reserva.Situacao.ATENDIDA) {
                return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    /**
     * Marca uma reserva atendida como retirada. Chamado pelo {@code ServicoEmprestimo}
     * depois que o exemplar virou empréstimo.
     *
     * @param reserva reserva atendida
     */
    public void concluirRetirada(Reserva reserva) {
        reserva.retirar();
        aguardandoRetirada.remove(reserva);
    }

    /**
     * Devolve ao acervo um exemplar que estava separado para uma reserva e o oferece
     * ao próximo elegível da fila. Não faz nada se o código for nulo.
     */
    private void liberarExemplar(String isbn, String codigoExemplar) {
        if (codigoExemplar == null) {
            return;
        }
        Exemplar exemplar = catalogo.obterExemplar(codigoExemplar);
        exemplar.setSituacao(Exemplar.Situacao.DISPONIVEL);
        atenderProximaReserva(isbn, exemplar);
    }
}
