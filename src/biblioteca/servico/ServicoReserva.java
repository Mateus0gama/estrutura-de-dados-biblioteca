package biblioteca.servico;

import biblioteca.estruturas.Fila;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Reserva;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ServicoReserva {

    private final ServicoCatalogo catalogo;
    private final ServicoUsuario servicoUsuario;
    private final Relogio relogio;
    private final Map<String, Fila<Reserva>> filasPorIsbn;
    private int proximoId = 1;

    public ServicoReserva(ServicoCatalogo catalogo, ServicoUsuario servicoUsuario, Relogio relogio) {
        this.catalogo = catalogo;
        this.servicoUsuario = servicoUsuario;
        this.relogio = relogio;
        this.filasPorIsbn = new LinkedHashMap<>();
    }

    public Reserva reservar(String matricula, String isbn) {
        var usuario = servicoUsuario.obterPorMatricula(matricula);
        if (!usuario.podeEmprestar()) {
            throw new RegraNegocioException("Usuário não pode realizar empréstimos no momento.");
        }

        var exemplarDisponivel = catalogo.buscarExemplarDisponivel(isbn);

        int id = proximoId++;
        LocalDate dataReserva = relogio.hoje();
        LocalDate dataLimite = dataReserva.plusDays(2);

        Reserva reserva = new Reserva(id, matricula, isbn, dataReserva, dataLimite);

        if (exemplarDisponivel.isPresent()) {
            Exemplar exemplar = exemplarDisponivel.get();
            exemplar.setSituacao(Exemplar.Situacao.RESERVADO);
            reserva.atender();
        } else {
            filasPorIsbn.computeIfAbsent(isbn, k -> new Fila<>()).enfileirar(reserva);
        }

        return reserva;
    }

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
            if (!usuario.podeEmprestar()) {
                proxima.cancelar();
                continue;
            }
            proxima.atender();
            exemplar.setSituacao(Exemplar.Situacao.RESERVADO);
            return;
        }
    }

    public boolean cancelarReserva(String isbn, String matricula) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null) {
            return false;
        }

        for (Reserva r : fila) {
            if (r.estaPendente() && r.getMatricula().equals(matricula)) {
                r.cancelar();
                return fila.remover(item -> item == r);
            }
        }
        return false;
    }

    public int posicaoNaFila(String isbn, String matricula) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null) {
            return -1;
        }
        return fila.posicaoDe(r -> r.estaPendente() && r.getMatricula().equals(matricula));
    }

    public List<Reserva> consultarReservasPorUsuario(String matricula) {
        List<Reserva> resultado = new ArrayList<>();
        for (Fila<Reserva> fila : filasPorIsbn.values()) {
            for (Reserva r : fila) {
                if (r.getMatricula().equals(matricula)) {
                    resultado.add(r);
                }
            }
        }
        return resultado;
    }

    public int expirarReservasVencidas(String isbn) {
        Fila<Reserva> fila = filasPorIsbn.get(isbn);
        if (fila == null || fila.estaVazia()) {
            return 0;
        }

        LocalDate hoje = relogio.hoje();
        List<Reserva> vencidas = new ArrayList<>();
        for (Reserva r : fila) {
            if (r.estaPendente() && hoje.isAfter(r.getDataLimite())) {
                vencidas.add(r);
            }
        }

        int removidas = 0;
        for (Reserva r : vencidas) {
            r.expirar();
            if (fila.remover(item -> item == r)) {
                removidas++;
            }
        }
        return removidas;
    }

    public int expirarTodasReservasVencidas() {
        int total = 0;
        for (String isbn : filasPorIsbn.keySet()) {
            total += expirarReservasVencidas(isbn);
        }
        return total;
    }
}