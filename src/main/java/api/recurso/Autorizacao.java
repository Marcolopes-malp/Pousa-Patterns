package api.recurso;

import api.ErroApi;
import model.Hospede;
import model.Reserva;

/**
 * Regras de autorização por dono do recurso (mesmas regras das telas JSP da M1).
 */
final class Autorizacao {

    private Autorizacao() {
    }

    /** A reserva só pode ser vista/alterada pelo próprio titular ou pela recepção (senão HTTP 403). */
    static void exigirTitularOuRecepcao(Hospede usuario, Reserva reserva) {
        boolean titular = reserva.getHospede() != null && reserva.getHospede().getId() == usuario.getId();
        if (!titular && !usuario.isRecepcao()) {
            throw ErroApi.proibido("Você não tem permissão para acessar esta reserva.");
        }
    }

    /** Os dados de um hóspede só podem ser vistos por ele mesmo ou pela recepção (senão HTTP 403). */
    static void exigirProprioOuRecepcao(Hospede usuario, int hospedeId) {
        if (usuario.getId() != hospedeId && !usuario.isRecepcao()) {
            throw ErroApi.proibido("Você não tem permissão para acessar os dados deste hóspede.");
        }
    }
}
