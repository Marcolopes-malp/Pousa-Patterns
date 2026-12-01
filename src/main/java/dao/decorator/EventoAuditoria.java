package dao.decorator;

/**
 * Registro imutável de uma operação de escrita sobre uma reserva.
 *
 * @param instante          data e hora (ISO-8601) em que a operação foi concluída
 * @param operacao          tipo da operação realizada
 * @param reservaId         identificador da reserva afetada
 * @param codigoLocalizador código localizador da reserva (quando conhecido)
 * @param status            status da reserva após a operação (quando aplicável)
 */
public record EventoAuditoria(String instante, OperacaoAuditada operacao, int reservaId,
                              String codigoLocalizador, String status) {
}
