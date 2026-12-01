package service;

import java.util.List;

/**
 * Dados de entrada para criar uma reserva (corpo JSON de {@code POST /api/reservas}).
 *
 * @param acomodacaoId       acomodação desejada (obrigatório)
 * @param dataCheckIn        data de entrada no formato AAAA-MM-DD (obrigatório)
 * @param dataCheckOut       data de saída no formato AAAA-MM-DD (obrigatório)
 * @param quantidadeHospedes número de ocupantes (obrigatório, maior que zero)
 * @param formaPagamento     PIX, CARTAO_CREDITO, TRANSFERENCIA ou DINHEIRO (padrão: PIX)
 * @param observacoes        pedidos especiais (opcional)
 * @param servicos           códigos dos serviços adicionais: cafe, transfer, passeio, spa (opcional)
 * @param hospedeId          titular da reserva; usado somente quando a recepção reserva para um hóspede
 */
public record PedidoReserva(Integer acomodacaoId, String dataCheckIn, String dataCheckOut,
                            Integer quantidadeHospedes, String formaPagamento, String observacoes,
                            List<String> servicos, Integer hospedeId) {
}
