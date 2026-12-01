package api.decorator;

import api.ManipuladorRota;
import api.RequisicaoApi;

/**
 * DECORATOR concreto: só deixa a requisição seguir se houver usuário logado (senão HTTP 401).
 */
public class ExigeAutenticacao extends ManipuladorRotaDecorator {

    public ExigeAutenticacao(ManipuladorRota decorado) {
        super(decorado);
    }

    @Override
    protected void verificar(RequisicaoApi requisicao) {
        requisicao.usuarioObrigatorio();
    }
}
