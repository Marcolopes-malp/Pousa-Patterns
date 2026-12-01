package dao.decorator;

import dao.ReservaRepositorio;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import model.Reserva;

/**
 * Padrão de Projeto Estrutural: DECORATOR (GoF) — implementação manual, sem framework.
 *
 * Papel "Decorator" abstrato: implementa a mesma interface do componente ({@link ReservaRepositorio})
 * e mantém uma referência a outro componente, para o qual delega todas as operações.
 * As subclasses concretas sobrescrevem apenas os métodos em que acrescentam comportamento
 * (validação, auditoria, log), sem alterar o {@code ReservaDAO} original (Open/Closed).
 *
 * Como todo decorator É-UM ReservaRepositorio, qualquer combinação deles pode substituir o DAO
 * em quem depende da interface (Liskov) — ex.: {@code new Log(new Auditoria(new Validacao(new ReservaDAO())))}.
 */
public abstract class ReservaRepositorioDecorator implements ReservaRepositorio {

    private final ReservaRepositorio decorado;

    protected ReservaRepositorioDecorator(ReservaRepositorio decorado) {
        this.decorado = Objects.requireNonNull(decorado, "O repositório decorado não pode ser nulo.");
    }

    @Override
    public int cadastrar(Reserva reserva) throws ClassNotFoundException, SQLException {
        return decorado.cadastrar(reserva);
    }

    @Override
    public void atualizar(Reserva reserva) throws ClassNotFoundException, SQLException {
        decorado.atualizar(reserva);
    }

    @Override
    public void deletar(int id) throws ClassNotFoundException, SQLException {
        decorado.deletar(id);
    }

    @Override
    public Reserva consultarById(int id) throws ClassNotFoundException, SQLException {
        return decorado.consultarById(id);
    }

    @Override
    public List<Reserva> consultarTodos() throws ClassNotFoundException, SQLException {
        return decorado.consultarTodos();
    }

    @Override
    public List<Reserva> listarPorHospede(int hospedeId) throws ClassNotFoundException, SQLException {
        return decorado.listarPorHospede(hospedeId);
    }

    @Override
    public int contarReservasSobrepostas(int acomodacaoId, String checkIn, String checkOut, int reservaIdIgnorar)
            throws ClassNotFoundException, SQLException {
        return decorado.contarReservasSobrepostas(acomodacaoId, checkIn, checkOut, reservaIdIgnorar);
    }
}
