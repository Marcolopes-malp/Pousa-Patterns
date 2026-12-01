package api.recurso;

import api.ErroApi;
import api.RequisicaoApi;
import api.RespostaApi;
import api.representacao.CheckInJson;
import api.representacao.HospedeJson;
import api.representacao.ReservaJson;
import api.representacao.ServicoJson;
import dao.HospedeRepositorio;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import model.Hospede;
import model.Reserva;
import model.StatusReserva;
import service.AlteracaoReserva;
import service.PedidoReserva;
import service.RecursoNaoEncontradoException;
import service.ReservaService;

/**
 * Recurso REST {@code /api/reservas}: CRUD, sub-recursos dos relacionamentos e check-in.
 * Apenas traduz HTTP ⇄ domínio; as regras de negócio ficam no {@link ReservaService}.
 */
public class ReservaRecurso {

    private final ReservaService service;
    private final HospedeRepositorio hospedes;

    public ReservaRecurso(ReservaService service, HospedeRepositorio hospedes) {
        this.service = service;
        this.hospedes = hospedes;
    }

    /** GET /reservas[?status=CONFIRMADA] — recepção. */
    public RespostaApi listar(RequisicaoApi req) throws Exception {
        List<Reserva> todas = service.listarTodas();
        Optional<String> status = req.parametro("status");
        List<Reserva> resultado = status.isPresent() ? filtrarPorStatus(todas, status.get()) : todas;
        return RespostaApi.ok(ReservaJson.de(resultado, req.prefixo()));
    }

    /** GET /reservas/{id} — titular ou recepção. */
    public RespostaApi buscar(RequisicaoApi req) throws Exception {
        Reserva reserva = reservaAutorizada(req);
        return RespostaApi.ok(ReservaJson.de(reserva, req.prefixo()));
    }

    /** POST /reservas — usuário autenticado; responde 201 Created + Location. */
    public RespostaApi criar(RequisicaoApi req) throws Exception {
        PedidoReserva pedido = req.corpo(PedidoReserva.class);
        Hospede titular = titularDoPedido(req.usuarioObrigatorio(), pedido);
        Reserva criada = service.criar(pedido, titular);
        ReservaJson corpo = ReservaJson.de(criada, req.prefixo());
        return RespostaApi.criado(corpo, corpo.links().get("self"));
    }

    /** PUT /reservas/{id} — recepção. */
    public RespostaApi substituir(RequisicaoApi req) throws Exception {
        AlteracaoReserva alteracao = req.corpo(AlteracaoReserva.class);
        Reserva alterada = service.substituir(req.idDoCaminho("id"), alteracao);
        return RespostaApi.ok(ReservaJson.de(alterada, req.prefixo()));
    }

    /** DELETE /reservas/{id} — recepção; responde 204 No Content. */
    public RespostaApi remover(RequisicaoApi req) throws Exception {
        service.remover(req.idDoCaminho("id"));
        return RespostaApi.semConteudo();
    }

    /** GET /reservas/{id}/servicos — lado N do relacionamento 1:N. */
    public RespostaApi servicos(RequisicaoApi req) throws Exception {
        Reserva reserva = reservaAutorizada(req);
        return RespostaApi.ok(ServicoJson.de(reserva.getServicos()));
    }

    /** GET /reservas/{id}/hospede — titular da reserva. */
    public RespostaApi hospede(RequisicaoApi req) throws Exception {
        Reserva reserva = reservaAutorizada(req);
        if (reserva.getHospede() == null) {
            throw new RecursoNaoEncontradoException("A reserva #" + reserva.getId() + " não possui hóspede titular.");
        }
        return RespostaApi.ok(HospedeJson.de(reserva.getHospede(), req.prefixo()));
    }

    /** POST /reservas/{id}/checkin — automação do check-in (gera PIN da fechadura). */
    public RespostaApi checkIn(RequisicaoApi req) throws Exception {
        ReservaService.ResultadoCheckIn resultado = service.checkIn(req.idDoCaminho("id"), req.usuarioObrigatorio());
        return RespostaApi.ok(CheckInJson.de(resultado, req.prefixo()));
    }

    private Reserva reservaAutorizada(RequisicaoApi req) throws Exception {
        Reserva reserva = service.buscarObrigatoria(req.idDoCaminho("id"));
        Autorizacao.exigirTitularOuRecepcao(req.usuarioObrigatorio(), reserva);
        return reserva;
    }

    /**
     * Cliente reserva sempre para si mesmo; a recepção informa o titular em "hospedeId".
     */
    private Hospede titularDoPedido(Hospede usuario, PedidoReserva pedido) throws Exception {
        if (!usuario.isRecepcao()) {
            exigirMesmoHospede(usuario, pedido.hospedeId());
            return usuario;
        }
        if (pedido.hospedeId() == null) {
            throw new IllegalArgumentException("Informe 'hospedeId' do titular ao reservar pela recepção.");
        }
        Hospede titular = hospedes.consultarById(pedido.hospedeId());
        if (titular == null) {
            throw new IllegalArgumentException("Hóspede #" + pedido.hospedeId() + " não existe.");
        }
        titular.setSenha(null);
        return titular;
    }

    private static void exigirMesmoHospede(Hospede usuario, Integer hospedeId) {
        if (hospedeId != null && hospedeId != usuario.getId()) {
            throw ErroApi.proibido("Você só pode criar reservas em seu próprio nome.");
        }
    }

    private static List<Reserva> filtrarPorStatus(List<Reserva> reservas, String status) {
        StatusReserva filtro = StatusReserva.fromString(status);
        if (!filtro.name().equalsIgnoreCase(status.trim())) {
            throw new IllegalArgumentException("Status inválido no filtro: " + status);
        }
        List<Reserva> filtradas = new ArrayList<>();
        for (Reserva r : reservas) {
            if (filtro.name().equalsIgnoreCase(r.getStatus())) {
                filtradas.add(r);
            }
        }
        return filtradas;
    }
}
