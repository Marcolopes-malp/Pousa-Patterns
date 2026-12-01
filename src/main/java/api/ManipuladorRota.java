package api;

/**
 * Componente que trata uma rota da API (papel "Component" do DECORATOR de rotas).
 * Pode ser decorado por {@code ExigeAutenticacao} e {@code ExigeRecepcao}.
 */
@FunctionalInterface
public interface ManipuladorRota {

    RespostaApi tratar(RequisicaoApi requisicao) throws Exception;
}
