package service;

/**
 * Dados de substituição de uma reserva (corpo JSON de {@code PUT /api/reservas/{id}}).
 * Segue a semântica do PUT: todos os campos editáveis são enviados; valor da diária e
 * valor total são recalculados pelo servidor (Strategy). Os serviços contratados são mantidos.
 */
public record AlteracaoReserva(Integer acomodacaoId, String dataCheckIn, String dataCheckOut,
                               Integer quantidadeHospedes, String formaPagamento, String observacoes,
                               String status) {
}
