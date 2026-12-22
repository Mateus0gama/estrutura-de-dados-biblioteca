package biblioteca.servico;

import biblioteca.estruturas.Fila;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import biblioteca.modelo.Usuario;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import biblioteca.modelo.TipoOperacao;

/**
 * Mantém a fila FIFO por ISBN e o histórico de reservas, inclusive após a retirada.
 * O serviço de empréstimos compartilha a política de elegibilidade e o prazo de retirada.
 */
public class ServicoReserva {

    private final ServicoCatalogo catalogo;
    private final ServicoUsuario servicoUsuario;
    private final Relogio relogio;
    private final ServicoHistorico historico;
    private final Map<String, Fila<Reserva>> filasPorIsbn;
    private final List<Reserva> reservasRegistradas;
    private Predicate<Usuario> regraElegibilidade;
    private int prazoRetiradaDias = 2;
    private int proximoId = 1;



public ServicoReserva(ServicoCatalogo catalogo,
                      ServicoUsuario servicoUsuario,
                      Relogio relogio) {

    this(catalogo, servicoUsuario, relogio,
         new ServicoHistorico(relogio));
}

public ServicoReserva(ServicoCatalogo catalogo,
                      ServicoUsuario servicoUsuario,
                      Relogio relogio,
                      ServicoHistorico historico) {

    this.catalogo = catalogo;
    this.servicoUsuario = servicoUsuario;
    this.relogio = relogio;
    this.historico = Objects.requireNonNull(historico);

    this.filasPorIsbn = new LinkedHashMap<>();
    this.reservasRegistradas = new ArrayList<>();
    this.regraElegibilidade = Usuario::podeEmprestar;
}


private void registrarHistorico(
        TipoOperacao tipo,
        Reserva reserva,
        String descricao) {

    String chave;

    if (tipo == TipoOperacao.RESERVA
            || reserva.getCodigoExemplar() == null) {

        chave = ServicoAdministracao.chaveTitulo(
                reserva.getIsbn());

    } else {
        chave = ServicoAdministracao.chaveExemplar(
                reserva.getCodigoExemplar());
    }

    historico.registrar(
        tipo,
        chave,
        descricao + " | Reserva #" + reserva.getId()
            + " | ISBN: " + reserva.getIsbn()
            + " | Usuário: " + reserva.getMatricula()
    );
}

    
  /** Configura a validação de empréstimo e o prazo usado quando uma reserva é atendida. */
    public void configurarRegras(Predicate<Usuario> regraElegibilidade, int prazoRetiradaDias) {
        if (prazoRetiradaDias <= 0) {
            throw new IllegalArgumentException("O prazo de retirada deve ser maior que zero.");
        }
        this.regraElegibilidade = Objects.requireNonNull(regraElegibilidade);
        this.prazoRetiradaDias = prazoRetiradaDias;
    }

    public Reserva reservar(String matricula, String isbn) {
        var usuario = servicoUsuario.obterPorMatricula(matricula);
        if (!regraElegibilidade.test(usuario)) {
            throw new RegraNegocioException("Usuário não pode realizar empréstimos no momento.");
        }

        catalogo.obterPorIsbn(isbn);
        expirarReservasVencidas(isbn);
        var exemplarDisponivel = catalogo.buscarExemplarDisponivel(isbn);

        int id = proximoId++;
        LocalDate dataReserva = relogio.hoje();
        LocalDate dataLimite = dataReserva.plusDays(prazoRetiradaDias);

        Reserva reserva = new Reserva(id, matricula, isbn, dataReserva, dataLimite);
        reservasRegistradas.add(reserva);
        registrarHistorico(TipoOperacao.RESERVA, reserva, "Reserva cadastrada");

        Fila<Reserva> fila = filasPorIsbn.computeIfAbsent(isbn, k -> new Fila<>());
        if (fila.estaVazia() && exemplarDisponivel.isPresent()) {
            Exemplar exemplar = exemplarDisponivel.get();
            exemplar.setSituacao(Exemplar.Situacao.RESERVADO);
            reserva.atenderComExemplar(exemplar.getCodigoPatrimonial(), relogio.hoje().plusDays(prazoRetiradaDias));
            registrarHistorico( TipoOperacao.ATENDIMENTO_RESERVA,reserva,"Reserva atendida");
        } else {
            fila.enfileirar(reserva);
            if (exemplarDisponivel.isPresent()) {
                atenderProximaReserva(isbn, exemplarDisponivel.get());
            }
        }

        return reserva;
    }

    public void atenderProximaReserva(String isbn, Exemplar exemplar) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null || fila.estaVazia()) {
            return;
        }
        if (!exemplar.getTitulo().getIsbn().equals(isbn)) {
            throw new RegraNegocioException("O exemplar informado não pertence ao título da reserva.");
        }
        if (exemplar.getSituacao() != Exemplar.Situacao.DISPONIVEL) {
            throw new RegraNegocioException("O exemplar precisa estar disponível para atender uma reserva.");
        }

        expirarReservasVencidas(isbn);

        while (!fila.estaVazia()) {
            Reserva proxima = fila.desenfileirar();
            if (!proxima.estaPendente()) {
                continue;
            }
            var usuario = servicoUsuario.obterPorMatricula(proxima.getMatricula());
            if (!regraElegibilidade.test(usuario)) {
                proxima.cancelar();
                registrarHistorico( TipoOperacao.CANCELAMENTO_RESERVA, proxima, "Reserva cancelada por usuário inelegível");
                continue;
                
            }
            proxima.atenderComExemplar(exemplar.getCodigoPatrimonial(),
                    relogio.hoje().plusDays(prazoRetiradaDias));
            exemplar.setSituacao(Exemplar.Situacao.RESERVADO);
            registrarHistorico( TipoOperacao.ATENDIMENTO_RESERVA, proxima, "Reserva atendida");
            return;
        }
    }

    public boolean cancelarReserva(String isbn, String matricula) {
        expirarReservasVencidas(isbn);
        for (Reserva reserva : reservasRegistradas) {
            if (!reserva.getIsbn().equals(isbn) || !reserva.getMatricula().equals(matricula)) {
                continue;
            }
            if (reserva.estaPendente()) {
                Fila<Reserva> fila = filasPorIsbn.get(isbn);
                if (fila != null && fila.remover(item -> item == reserva)) {
                    reserva.cancelar();
                    registrarHistorico( TipoOperacao.CANCELAMENTO_RESERVA, reserva, "Reserva pendente cancelada");
                    return true;
                }
            } else if (reserva.getSituacao() == Reserva.Situacao.ATENDIDA) {
                reserva.cancelar();
                registrarHistorico(TipoOperacao.CANCELAMENTO_RESERVA, reserva, "Reserva atendida cancelada");
                liberarExemplarEAtenderProxima(reserva);
                return true;
            }
        }
        return false;
    }

    public Optional<Reserva> obterAtendidaPara(String matricula, String isbn) {
        expirarReservasVencidas(isbn);
        return reservasRegistradas.stream()
                .filter(r -> r.getMatricula().equals(matricula)
                        && r.getIsbn().equals(isbn)
                        && r.getSituacao() == Reserva.Situacao.ATENDIDA)
                .findFirst();
    }

    public void concluirRetirada(Reserva reserva) {
        if (reserva == null || reserva.getSituacao() != Reserva.Situacao.ATENDIDA) {
            throw new RegraNegocioException("A reserva não está aguardando retirada.");
        }
        reserva.retirar();
    }

    public boolean temReservaAtivaPara(String isbn) {
        expirarReservasVencidas(isbn);
        return reservasRegistradas.stream().anyMatch(r -> r.getIsbn().equals(isbn)
                && (r.estaPendente() || r.getSituacao() == Reserva.Situacao.ATENDIDA));
    }

    private void liberarExemplarEAtenderProxima(Reserva reserva) {
        if (reserva.getCodigoExemplar() == null) {
            return;
        }
        Exemplar exemplar = catalogo.obterExemplar(reserva.getCodigoExemplar());
        if (exemplar.getSituacao() == Exemplar.Situacao.RESERVADO) {
            exemplar.setSituacao(Exemplar.Situacao.DISPONIVEL);
            atenderProximaReserva(reserva.getIsbn(), exemplar);
        }
    }

    public int posicaoNaFila(String isbn, String matricula) {
        expirarReservasVencidas(isbn);
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null) {
            return -1;
        }
        return fila.posicaoDe(r -> r.estaPendente() && r.getMatricula().equals(matricula));
    }

    public List<Reserva> consultarReservasPorUsuario(String matricula) {
        List<Reserva> resultado = new ArrayList<>();
        for (Reserva reserva : reservasRegistradas) {
            if (reserva.getMatricula().equals(matricula)) {
                resultado.add(reserva);
            }
        }
        return resultado;
    }

    public int expirarReservasVencidas(String isbn) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        LocalDate hoje = relogio.hoje();
        List<Reserva> vencidas = new ArrayList<>();
        if (fila != null) {
            for (Reserva r : fila) {
                if (r.estaPendente() && hoje.isAfter(r.getDataLimite())) {
                    vencidas.add(r);
                }
            }
        }

        int removidas = 0;
        for (Reserva r : vencidas) {
            r.expirar();
            if (fila != null) {
                fila.remover(item -> item == r);
            }
            registrarHistorico( TipoOperacao.EXPIRACAO_RESERVA, r, "Reserva pendente expirada"  );
            removidas++;
        }

        List<Reserva> atendidasVencidas = new ArrayList<>();
        for (Reserva reserva : reservasRegistradas) {
            if (reserva.getIsbn().equals(isbn)
                    && reserva.getSituacao() == Reserva.Situacao.ATENDIDA
                    && hoje.isAfter(reserva.getDataLimite())) {
                atendidasVencidas.add(reserva);
            }
        }
        // O atendimento verifica vencimentos novamente. Expire todo o lote antes
        // de liberar o primeiro exemplar para evitar uma segunda liberação.
        for (Reserva reserva : atendidasVencidas) {
            reserva.expirar();
             registrarHistorico( TipoOperacao.EXPIRACAO_RESERVA, reserva, "Reserva atendida expirada" );
            removidas++;
        }
        for (Reserva reserva : atendidasVencidas) {
            liberarExemplarEAtenderProxima(reserva);
        }
        return removidas;
    }

    public int expirarTodasReservasVencidas() {
        int total = 0;
        for (String isbn : new ArrayList<>(filasPorIsbn.keySet())) {
            total += expirarReservasVencidas(isbn);
        }
        return total;
    }
}
