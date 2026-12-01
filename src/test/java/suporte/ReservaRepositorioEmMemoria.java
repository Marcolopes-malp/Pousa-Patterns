package suporte;

import dao.ReservaRepositorio;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Reserva;

/**
 * Implementação falsa (em memória) do repositório de reservas, usada nos testes.
 * Só é possível porque Service, Decorators e API dependem da interface (DIP).
 */
public class ReservaRepositorioEmMemoria implements ReservaRepositorio {

    private final Map<Integer, Reserva> reservas = new LinkedHashMap<>();
    private int proximoId = 1;
    private int chamadas;

    @Override
    public int cadastrar(Reserva reserva) {
        chamadas++;
        int id = proximoId++;
        reserva.setId(id);
        reservas.put(id, reserva);
        return id;
    }

    @Override
    public void atualizar(Reserva reserva) {
        chamadas++;
        reservas.put(reserva.getId(), reserva);
    }

    @Override
    public void deletar(int id) {
        chamadas++;
        reservas.remove(id);
    }

    @Override
    public Reserva consultarById(int id) {
        chamadas++;
        return reservas.get(id);
    }

    @Override
    public List<Reserva> consultarTodos() {
        chamadas++;
        return new ArrayList<>(reservas.values());
    }

    @Override
    public List<Reserva> listarPorHospede(int hospedeId) {
        chamadas++;
        List<Reserva> doHospede = new ArrayList<>();
        for (Reserva r : reservas.values()) {
            if (r.getHospede() != null && r.getHospede().getId() == hospedeId) {
                doHospede.add(r);
            }
        }
        return doHospede;
    }

    @Override
    public int contarReservasSobrepostas(int acomodacaoId, String checkIn, String checkOut, int reservaIdIgnorar) {
        chamadas++;
        int total = 0;
        for (Reserva r : reservas.values()) {
            boolean mesmaAcomodacao = r.getAcomodacaoId() == acomodacaoId;
            boolean ativa = !"CANCELADA".equalsIgnoreCase(r.getStatus());
            boolean sobrepoe = r.getDataCheckIn().compareTo(checkOut) < 0 && r.getDataCheckOut().compareTo(checkIn) > 0;
            if (mesmaAcomodacao && ativa && sobrepoe && r.getId() != reservaIdIgnorar) {
                total++;
            }
        }
        return total;
    }

    /** Quantidade de chamadas que chegaram até este repositório (útil para provar o bloqueio dos decorators). */
    public int chamadas() {
        return chamadas;
    }

    public int quantidade() {
        return reservas.size();
    }
}
