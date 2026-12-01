package api.representacao;

import model.strategy.ResultadoCalculoPreco;
import service.ReservaService.ResultadoCheckIn;

/**
 * Resultado do check-in automatizado: PIN da fechadura, resumo financeiro e reserva atualizada.
 */
public record CheckInJson(String mensagem, boolean jaRealizado, Integer pinAcesso,
                          ResumoFinanceiro resumoFinanceiro, ReservaJson reserva) {

    public static CheckInJson de(ResultadoCheckIn resultado, String prefixo) {
        ReservaJson reserva = ReservaJson.de(resultado.getReserva(), prefixo);
        if (resultado.isJaRealizado()) {
            return new CheckInJson("O check-in desta reserva já havia sido realizado.", true, null, null, reserva);
        }
        return new CheckInJson("Check-in realizado com sucesso.", false, resultado.getPin(),
                ResumoFinanceiro.de(resultado.getCalculo()), reserva);
    }

    public record ResumoFinanceiro(long noites, double subtotalDiarias, double descontoEstadia, double totalServicos,
                                   double taxaAmbiental, double descontoPix, double total) {

        static ResumoFinanceiro de(ResultadoCalculoPreco c) {
            if (c == null) {
                return null;
            }
            return new ResumoFinanceiro(c.getNoites(), Valores.duasCasas(c.getSubtotalDiarias()),
                    Valores.duasCasas(c.getValorDescontoEstadia()), Valores.duasCasas(c.getTotalServicos()),
                    Valores.duasCasas(c.getTaxaAmbiental()), Valores.duasCasas(c.getValorDescontoPix()),
                    Valores.duasCasas(c.getValorTotalFinal()));
        }
    }
}
