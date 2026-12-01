package dao.decorator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Coleção de primeira classe (Calistenia de Objetos) com os eventos de auditoria mais recentes.
 * Thread-safe e com capacidade limitada, descartando os eventos mais antigos.
 */
public class RegistroAuditoria {

    private final Deque<EventoAuditoria> eventos = new ArrayDeque<>();
    private final int capacidade;

    public RegistroAuditoria(int capacidade) {
        if (capacidade <= 0) {
            throw new IllegalArgumentException("A capacidade do registro de auditoria deve ser positiva.");
        }
        this.capacidade = capacidade;
    }

    public synchronized void registrar(EventoAuditoria evento) {
        eventos.addFirst(evento);
        if (eventos.size() > capacidade) {
            eventos.removeLast();
        }
    }

    /**
     * @return cópia dos eventos, do mais recente para o mais antigo
     */
    public synchronized List<EventoAuditoria> recentes() {
        return new ArrayList<>(eventos);
    }

    public synchronized int quantidade() {
        return eventos.size();
    }
}
