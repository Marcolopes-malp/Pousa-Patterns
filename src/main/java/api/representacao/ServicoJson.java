package api.representacao;

import java.util.ArrayList;
import java.util.List;
import model.ItemServico;

/**
 * Representação JSON de um serviço adicional (lado N do relacionamento 1:N com a Reserva).
 */
public record ServicoJson(int id, String nome, String descricao, double precoUnitario, int quantidade, double subtotal) {

    public static ServicoJson de(ItemServico item) {
        return new ServicoJson(item.getId(), item.getNome(), item.getDescricao(),
                Valores.duasCasas(item.getPrecoUnitario()), item.getQuantidade(), Valores.duasCasas(item.getSubtotal()));
    }

    public static List<ServicoJson> de(List<ItemServico> itens) {
        List<ServicoJson> lista = new ArrayList<>();
        if (itens == null) {
            return lista;
        }
        for (ItemServico item : itens) {
            lista.add(de(item));
        }
        return lista;
    }
}
