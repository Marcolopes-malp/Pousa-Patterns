package dao.decorator;

import dao.ReservaRepositorio;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;
import model.Reserva;

/**
 * DECORATOR concreto: log de desempenho e de falhas de cada operação do repositório.
 *
 * Mede o tempo de execução de qualquer chamada ao repositório decorado e escreve uma linha
 * de log com o resultado. Falhas são registradas e relançadas sem alteração, preservando
 * o contrato do componente original (Liskov).
 */
public class LogReservaRepositorio extends ReservaRepositorioDecorator {

    private static final Logger LOGGER = Logger.getLogger(LogReservaRepositorio.class.getName());

    private final Consumer<String> saida;

    public LogReservaRepositorio(ReservaRepositorio decorado) {
        this(decorado, LOGGER::info);
    }

    public LogReservaRepositorio(ReservaRepositorio decorado, Consumer<String> saida) {
        super(decorado);
        if (saida == null) {
            throw new IllegalArgumentException("A saída de log é obrigatória.");
        }
        this.saida = saida;
    }

    @Override
    public int cadastrar(Reserva reserva) throws ClassNotFoundException, SQLException {
        return medir("cadastrar", () -> super.cadastrar(reserva));
    }

    @Override
    public void atualizar(Reserva reserva) throws ClassNotFoundException, SQLException {
        medir("atualizar(id=" + idDe(reserva) + ")", () -> {
            super.atualizar(reserva);
            return null;
        });
    }

    @Override
    public void deletar(int id) throws ClassNotFoundException, SQLException {
        medir("deletar(id=" + id + ")", () -> {
            super.deletar(id);
            return null;
        });
    }

    @Override
    public Reserva consultarById(int id) throws ClassNotFoundException, SQLException {
        return medir("consultarById(id=" + id + ")", () -> super.consultarById(id));
    }

    @Override
    public List<Reserva> consultarTodos() throws ClassNotFoundException, SQLException {
        return medir("consultarTodos", super::consultarTodos);
    }

    @Override
    public List<Reserva> listarPorHospede(int hospedeId) throws ClassNotFoundException, SQLException {
        return medir("listarPorHospede(hospedeId=" + hospedeId + ")", () -> super.listarPorHospede(hospedeId));
    }

    @Override
    public int contarReservasSobrepostas(int acomodacaoId, String checkIn, String checkOut, int reservaIdIgnorar)
            throws ClassNotFoundException, SQLException {
        return medir("contarReservasSobrepostas(acomodacaoId=" + acomodacaoId + ")",
                () -> super.contarReservasSobrepostas(acomodacaoId, checkIn, checkOut, reservaIdIgnorar));
    }

    private <T> T medir(String operacao, OperacaoRepositorio<T> chamada) throws ClassNotFoundException, SQLException {
        long inicio = System.nanoTime();
        try {
            T resultado = chamada.executar();
            saida.accept("[ReservaRepositorio] " + operacao + " OK em " + milissegundosDesde(inicio) + " ms");
            return resultado;
        } catch (ClassNotFoundException | SQLException | RuntimeException e) {
            saida.accept("[ReservaRepositorio] " + operacao + " FALHOU em " + milissegundosDesde(inicio)
                    + " ms: " + e.getMessage());
            throw e;
        }
    }

    private static long milissegundosDesde(long inicioNanos) {
        return (System.nanoTime() - inicioNanos) / 1_000_000;
    }

    private static int idDe(Reserva reserva) {
        return reserva == null ? 0 : reserva.getId();
    }

    @FunctionalInterface
    private interface OperacaoRepositorio<T> {
        T executar() throws ClassNotFoundException, SQLException;
    }
}
