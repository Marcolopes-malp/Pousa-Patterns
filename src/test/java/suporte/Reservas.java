package suporte;

import java.time.LocalDate;
import model.Hospede;
import model.Reserva;
import model.ReservaBuilder;

/**
 * Fábrica de reservas válidas para os testes.
 */
public final class Reservas {

    private Reservas() {
    }

    public static Reserva valida(Hospede titular) {
        return ReservaBuilder.novo()
                .comHospede(titular)
                .comPeriodo(LocalDate.now().plusDays(10), LocalDate.now().plusDays(13))
                .comQuantidadeHospedes(2)
                .comTipoQuarto("Suíte Standard Jardim Colonial")
                .comAcomodacaoId(4)
                .comValorDiaria(250.0)
                .comValorTotal(750.0)
                .comFormaPagamento("PIX")
                .comStatus("CONFIRMADA")
                .constroi();
    }

    public static Reserva valida() {
        return valida(null);
    }
}
