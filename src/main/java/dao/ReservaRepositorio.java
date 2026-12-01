package dao;

import java.sql.SQLException;
import java.util.List;
import model.Reserva;

/**
 * Abstração do repositório de Reservas (SOLID - DIP).
 *
 * As camadas de alto nível (Service, Commands e API REST) dependem desta interface,
 * nunca da implementação JDBC concreta. Isso permite:
 * - trocar a persistência (JDBC, memória, NoSQL) sem alterar quem a utiliza;
 * - empilhar DECORATORS (validação, auditoria, log) que respeitam o mesmo contrato (LSP);
 * - testar as regras de negócio com repositórios falsos em memória.
 */
public interface ReservaRepositorio {

    int cadastrar(Reserva reserva) throws ClassNotFoundException, SQLException;

    void atualizar(Reserva reserva) throws ClassNotFoundException, SQLException;

    void deletar(int id) throws ClassNotFoundException, SQLException;

    Reserva consultarById(int id) throws ClassNotFoundException, SQLException;

    List<Reserva> consultarTodos() throws ClassNotFoundException, SQLException;

    List<Reserva> listarPorHospede(int hospedeId) throws ClassNotFoundException, SQLException;

    int contarReservasSobrepostas(int acomodacaoId, String checkIn, String checkOut, int reservaIdIgnorar)
            throws ClassNotFoundException, SQLException;
}
