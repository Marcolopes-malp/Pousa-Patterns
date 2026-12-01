package api.recurso;

import api.RequisicaoApi;
import api.RespostaApi;
import api.representacao.AcomodacaoJson;
import dao.AcomodacaoRepositorio;
import model.Acomodacao;
import service.RecursoNaoEncontradoException;

/**
 * Recurso REST público {@code /api/acomodacoes}: catálogo da pousada.
 */
public class AcomodacaoRecurso {

    private final AcomodacaoRepositorio acomodacoes;

    public AcomodacaoRecurso(AcomodacaoRepositorio acomodacoes) {
        this.acomodacoes = acomodacoes;
    }

    /** GET /acomodacoes */
    public RespostaApi listar(RequisicaoApi req) {
        return RespostaApi.ok(AcomodacaoJson.de(acomodacoes.listarTodas(), req.prefixo()));
    }

    /** GET /acomodacoes/{id} */
    public RespostaApi buscar(RequisicaoApi req) {
        int id = req.idDoCaminho("id");
        Acomodacao acomodacao = acomodacoes.buscarPorId(id);
        if (acomodacao == null) {
            throw new RecursoNaoEncontradoException("Acomodação #" + id + " não encontrada.");
        }
        return RespostaApi.ok(AcomodacaoJson.de(acomodacao, req.prefixo()));
    }
}
