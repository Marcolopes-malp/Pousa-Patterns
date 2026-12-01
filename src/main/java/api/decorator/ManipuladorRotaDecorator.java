package api.decorator;

import api.ManipuladorRota;
import api.RequisicaoApi;
import api.RespostaApi;
import java.util.Objects;

/**
 * DECORATOR (GoF) aplicado às rotas da API — implementação manual, sem framework.
 *
 * Envolve um {@link ManipuladorRota} e executa uma verificação antes de delegar a ele.
 * Permite proteger qualquer rota sem alterar o recurso que a trata:
 * {@code new ExigeRecepcao(reservas::remover)}.
 */
public abstract class ManipuladorRotaDecorator implements ManipuladorRota {

    private final ManipuladorRota decorado;

    protected ManipuladorRotaDecorator(ManipuladorRota decorado) {
        this.decorado = Objects.requireNonNull(decorado, "O manipulador decorado não pode ser nulo.");
    }

    @Override
    public final RespostaApi tratar(RequisicaoApi requisicao) throws Exception {
        verificar(requisicao);
        return decorado.tratar(requisicao);
    }

    /**
     * Lança {@link api.ErroApi} quando a requisição não pode prosseguir.
     */
    protected abstract void verificar(RequisicaoApi requisicao);
}
