package dao;

import java.sql.SQLException;
import java.util.List;
import model.Hospede;

/**
 * Abstração do repositório de Hóspedes (SOLID - DIP).
 * Implementada por {@link HospedeDAO} (JDBC); Commands, Service e API dependem apenas deste contrato.
 */
public interface HospedeRepositorio {

    int cadastrar(Hospede hospede) throws ClassNotFoundException, SQLException;

    Hospede autenticar(String email, String senha) throws ClassNotFoundException, SQLException;

    Hospede buscarPorEmail(String email) throws ClassNotFoundException, SQLException;

    void atualizar(Hospede hospede) throws ClassNotFoundException, SQLException;

    void deletar(int id) throws ClassNotFoundException, SQLException;

    Hospede consultarById(int id) throws ClassNotFoundException, SQLException;

    List<Hospede> consultarTodos() throws ClassNotFoundException, SQLException;
}
