package api.recurso;

import api.RequisicaoApi;
import api.RespostaApi;
import api.representacao.HospedeJson;
import api.representacao.ReservaJson;
import dao.HospedeRepositorio;
import model.Hospede;
import service.RecursoNaoEncontradoException;
import service.ReservaService;

/**
 * Recurso REST {@code /api/hospedes}: dados do hóspede e suas reservas (relacionamento 1:N).
 */
public class HospedeRecurso {

    private final HospedeRepositorio hospedes;
    private final ReservaService reservas;

    public HospedeRecurso(HospedeRepositorio hospedes, ReservaService reservas) {
        this.hospedes = hospedes;
        this.reservas = reservas;
    }

    /** GET /hospedes — recepção. */
    public RespostaApi listar(RequisicaoApi req) throws Exception {
        return RespostaApi.ok(HospedeJson.de(hospedes.consultarTodos(), req.prefixo()));
    }

    /** GET /hospedes/{id} — o próprio hóspede ou a recepção. */
    public RespostaApi buscar(RequisicaoApi req) throws Exception {
        Hospede hospede = hospedeAutorizado(req);
        return RespostaApi.ok(HospedeJson.de(hospede, req.prefixo()));
    }

    /** GET /hospedes/{id}/reservas — todas as reservas de um hóspede (1:N). */
    public RespostaApi reservas(RequisicaoApi req) throws Exception {
        Hospede hospede = hospedeAutorizado(req);
        return RespostaApi.ok(ReservaJson.de(reservas.listarPorHospede(hospede.getId()), req.prefixo()));
    }

    private Hospede hospedeAutorizado(RequisicaoApi req) throws Exception {
        int id = req.idDoCaminho("id");
        Autorizacao.exigirProprioOuRecepcao(req.usuarioObrigatorio(), id);
        Hospede hospede = hospedes.consultarById(id);
        if (hospede == null) {
            throw new RecursoNaoEncontradoException("Hóspede #" + id + " não encontrado.");
        }
        return hospede;
    }
}
