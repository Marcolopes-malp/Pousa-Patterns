package dao.decorator;

import dao.ReservaRepositorio;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import model.Reserva;
import model.StatusReserva;

/**
 * DECORATOR concreto: barreira de integridade antes da gravação.
 *
 * Garante que nenhuma reserva inconsistente chegue ao banco, venha ela da tela JSP,
 * da API REST ou de qualquer outro cliente do repositório. Consultas passam direto.
 */
public class ValidacaoReservaRepositorio extends ReservaRepositorioDecorator {

    private static final int LIMITE_OBSERVACOES = 500;

    public ValidacaoReservaRepositorio(ReservaRepositorio decorado) {
        super(decorado);
    }

    @Override
    public int cadastrar(Reserva reserva) throws ClassNotFoundException, SQLException {
        validar(reserva);
        return super.cadastrar(reserva);
    }

    @Override
    public void atualizar(Reserva reserva) throws ClassNotFoundException, SQLException {
        validar(reserva);
        exigirIdentificador(reserva.getId());
        super.atualizar(reserva);
    }

    @Override
    public void deletar(int id) throws ClassNotFoundException, SQLException {
        exigirIdentificador(id);
        super.deletar(id);
    }

    private void validar(Reserva reserva) {
        if (reserva == null) {
            throw new IllegalArgumentException("Reserva não informada.");
        }
        exigirTexto(reserva.getCodigoLocalizador(), "O código localizador é obrigatório.");
        validarPeriodo(reserva.getDataCheckIn(), reserva.getDataCheckOut());
        exigirPositivo(reserva.getQuantidadeHospedes(), "A quantidade de hóspedes deve ser maior que zero.");
        exigirPositivo(reserva.getValorDiaria(), "O valor da diária deve ser maior que zero.");
        exigirNaoNegativo(reserva.getValorTotal(), "O valor total não pode ser negativo.");
        validarStatus(reserva.getStatus());
        validarObservacoes(reserva.getObservacoes());
    }

    private void validarPeriodo(String checkIn, String checkOut) {
        LocalDate entrada = converterData(checkIn, "check-in");
        LocalDate saida = converterData(checkOut, "check-out");
        if (!saida.isAfter(entrada)) {
            throw new IllegalArgumentException("A data de check-out deve ser posterior à data de check-in.");
        }
    }

    private LocalDate converterData(String data, String rotulo) {
        exigirTexto(data, "A data de " + rotulo + " é obrigatória.");
        try {
            return LocalDate.parse(data.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("A data de " + rotulo + " deve estar no formato AAAA-MM-DD.");
        }
    }

    private void validarStatus(String status) {
        exigirTexto(status, "O status da reserva é obrigatório.");
        boolean reconhecido = StatusReserva.fromString(status).name().equalsIgnoreCase(status.trim());
        if (!reconhecido) {
            throw new IllegalArgumentException("Status de reserva desconhecido: " + status);
        }
    }

    private void validarObservacoes(String observacoes) {
        if (observacoes != null && observacoes.length() > LIMITE_OBSERVACOES) {
            throw new IllegalArgumentException("As observações devem ter no máximo " + LIMITE_OBSERVACOES + " caracteres.");
        }
    }

    private void exigirIdentificador(int id) {
        exigirPositivo(id, "Identificador de reserva inválido: " + id);
    }

    private static void exigirTexto(String valor, String mensagem) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    private static void exigirPositivo(double valor, String mensagem) {
        if (valor <= 0) {
            throw new IllegalArgumentException(mensagem);
        }
    }

    private static void exigirNaoNegativo(double valor, String mensagem) {
        if (valor < 0) {
            throw new IllegalArgumentException(mensagem);
        }
    }
}
