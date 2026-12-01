package api.decorator;

import api.ErroApi;
import api.ManipuladorRota;
import api.RequisicaoApi;
import model.Hospede;

/**
 * DECORATOR concreto: restringe a rota à equipe de recepção
 * (sem login → HTTP 401; perfil de cliente → HTTP 403).
 */
public class ExigeRecepcao extends ManipuladorRotaDecorator {

    public ExigeRecepcao(ManipuladorRota decorado) {
        super(decorado);
    }

    @Override
    protected void verificar(RequisicaoApi requisicao) {
        Hospede usuario = requisicao.usuarioObrigatorio();
        if (!usuario.isRecepcao()) {
            throw ErroApi.proibido("Acesso restrito à equipe de recepção.");
        }
    }
}
