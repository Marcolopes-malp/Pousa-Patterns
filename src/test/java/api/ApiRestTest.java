package api;

import api.representacao.CheckInJson;
import api.representacao.ErroJson;
import api.representacao.ReservaJson;
import config.Dependencias;
import dao.AcomodacaoDAO;
import dao.decorator.OperacaoAuditada;
import dao.decorator.RegistroAuditoria;
import java.time.LocalDate;
import java.util.List;
import model.Hospede;
import model.strategy.CalculadoraPreco;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.ReservaService;
import suporte.HospedeRepositorioEmMemoria;
import suporte.ReservaRepositorioEmMemoria;
import suporte.SessaoFalsa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes da API REST: verbos, códigos de status, autorização, relacionamentos e Decorators.
 * Executados direto no roteador, com repositórios em memória (sem Tomcat e sem banco).
 */
class ApiRestTest {

    private RoteadorApi api;
    private RegistroAuditoria auditoria;
    private ReservaRepositorioEmMemoria reservas;
    private Hospede cliente;
    private Hospede outroCliente;
    private Hospede recepcao;

    @BeforeEach
    void preparar() {
        reservas = new ReservaRepositorioEmMemoria();
        auditoria = new RegistroAuditoria(50);
        HospedeRepositorioEmMemoria hospedes = new HospedeRepositorioEmMemoria();
        cliente = hospedes.adicionar("Carla Cliente", "carla@teste.com", "123456", "CLIENTE");
        outroCliente = hospedes.adicionar("Otávio Outro", "otavio@teste.com", "123456", "CLIENTE");
        recepcao = hospedes.adicionar("Rita Recepção", "rita@pousada.com", "admin123", "RECEPCAO");

        AcomodacaoDAO acomodacoes = new AcomodacaoDAO();
        ReservaService service = new ReservaService(
                Dependencias.decorarRepositorioDeReservas(reservas, auditoria), hospedes, acomodacoes, new CalculadoraPreco());
        api = ConfiguracaoApi.criarRoteador(service, hospedes, acomodacoes, auditoria);
    }

    // ---------------------------------------------------------------- utilitários

    private RespostaApi enviar(String metodo, String caminho, Hospede usuario, String json) {
        RequisicaoApi.Montador req = RequisicaoApi.de(metodo, caminho).sessao(new SessaoFalsa(usuario));
        if (json != null) {
            req.json(json);
        }
        return api.despachar(req.criar());
    }

    private RespostaApi get(String caminho, Hospede usuario) {
        return enviar("GET", caminho, usuario, null);
    }

    private static String novaReserva(int acomodacaoId, int diasAteEntrada, int noites, String extra) {
        LocalDate entrada = LocalDate.now().plusDays(diasAteEntrada);
        return "{\"acomodacaoId\": " + acomodacaoId + ", \"dataCheckIn\": \"" + entrada + "\", "
                + "\"dataCheckOut\": \"" + entrada.plusDays(noites) + "\", \"quantidadeHospedes\": 2, "
                + "\"formaPagamento\": \"PIX\", \"servicos\": [\"cafe\", \"transfer\"]" + extra + "}";
    }

    private ReservaJson criarReservaDoCliente(int diasAteEntrada) {
        RespostaApi resposta = enviar("POST", "/reservas", cliente, novaReserva(4, diasAteEntrada, 3, ""));
        assertEquals(201, resposta.status());
        return (ReservaJson) resposta.corpo();
    }

    private static int statusDoErro(RespostaApi resposta) {
        return assertInstanceOf(ErroJson.class, resposta.corpo()).status();
    }

    // ---------------------------------------------------------------- recursos públicos

    @Test
    @DisplayName("GET /acomodacoes → 200 com o catálogo; GET /acomodacoes/99 → 404 com erro em JSON")
    void catalogoPublico() {
        RespostaApi lista = get("/acomodacoes", null);
        assertEquals(200, lista.status());
        assertEquals(4, ((List<?>) lista.corpo()).size());

        RespostaApi inexistente = get("/acomodacoes/99", null);
        assertEquals(404, inexistente.status());
        assertEquals(404, statusDoErro(inexistente));
    }

    @Test
    @DisplayName("Rota desconhecida → 404; verbo não suportado → 405 com cabeçalho Allow")
    void rotasEVerbos() {
        assertEquals(404, get("/quartos", null).status());

        RespostaApi patch = enviar("PATCH", "/reservas/1", recepcao, "{}");
        assertEquals(405, patch.status());
        assertEquals("DELETE, GET, PUT", patch.cabecalho("Allow"));
    }

    // ---------------------------------------------------------------- autenticação e autorização (Decorators)

    @Test
    @DisplayName("Decorators de rota: sem login → 401; cliente na rota da recepção → 403; recepção → 200")
    void decoratorsDeAutorizacao() {
        assertEquals(401, get("/reservas", null).status());
        assertEquals(403, get("/reservas", cliente).status());
        assertEquals(200, get("/reservas", recepcao).status());
    }

    @Test
    @DisplayName("POST /sessao → 200 com credenciais corretas (sem expor senha) e 401 com senha errada")
    void login() {
        SessaoFalsa sessao = new SessaoFalsa();
        RespostaApi ok = api.despachar(RequisicaoApi.de("POST", "/sessao").sessao(sessao)
                .json("{\"email\": \"carla@teste.com\", \"senha\": \"123456\"}").criar());
        assertEquals(200, ok.status());
        assertEquals("carla@teste.com", sessao.usuarioLogado().orElseThrow().getEmail());
        assertFalse(Json.escrever(ok.corpo()).contains("senha"));

        RespostaApi errado = enviar("POST", "/sessao", null, "{\"email\": \"carla@teste.com\", \"senha\": \"errada\"}");
        assertEquals(401, errado.status());
    }

    // ---------------------------------------------------------------- CRUD de reservas

    @Test
    @DisplayName("POST /reservas → 201 Created + Location, com serviços (1:N) e total calculado")
    void criarReserva() {
        RespostaApi resposta = enviar("POST", "/reservas", cliente, novaReserva(4, 7, 3, ""));

        assertEquals(201, resposta.status());
        ReservaJson criada = (ReservaJson) resposta.corpo();
        assertEquals("/api/reservas/" + criada.id(), resposta.cabecalho("Location"));
        assertEquals("CONFIRMADA", criada.status());
        assertEquals(cliente.getId(), criada.hospede().id());
        assertEquals(2, criada.servicos().size());
        assertTrue(criada.valorTotal() > 0);
        assertEquals("/api/reservas/" + criada.id() + "/servicos", criada.links().get("servicos"));
    }

    @Test
    @DisplayName("POST /reservas → 415 sem JSON, 400 com JSON malformado ou dados inválidos")
    void criarReservaComErrosDeEntrada() {
        RespostaApi semJson = api.despachar(RequisicaoApi.de("POST", "/reservas")
                .sessao(new SessaoFalsa(cliente)).tipoConteudo("text/plain").corpo("oi").criar());
        assertEquals(415, semJson.status());

        assertEquals(400, enviar("POST", "/reservas", cliente, "{\"acomodacaoId\": ").status());
        assertEquals(400, enviar("POST", "/reservas", cliente, "{\"acomodacaoId\": \"quatro\"}").status());
        assertEquals(400, enviar("POST", "/reservas", cliente, novaReserva(4, -2, 3, "")).status());
        assertEquals(400, enviar("POST", "/reservas", cliente, "").status());
        assertEquals(0, reservas.quantidade());
    }

    @Test
    @DisplayName("POST /reservas → 409 Conflict quando a acomodação não tem vagas no período")
    void criarReservaSemVagas() {
        // Suíte Master (id 2) tem 1 vaga
        assertEquals(201, enviar("POST", "/reservas", cliente, novaReserva(2, 30, 3, "")).status());

        RespostaApi conflito = enviar("POST", "/reservas", outroCliente, novaReserva(2, 31, 2, ""));
        assertEquals(409, conflito.status());
    }

    @Test
    @DisplayName("POST /reservas: cliente não reserva em nome de outro (403); recepção informa o hospedeId (201)")
    void titularDaReserva() {
        String paraOutro = novaReserva(4, 8, 2, ", \"hospedeId\": " + outroCliente.getId());
        assertEquals(403, enviar("POST", "/reservas", cliente, paraOutro).status());

        RespostaApi pelaRecepcao = enviar("POST", "/reservas", recepcao, paraOutro);
        assertEquals(201, pelaRecepcao.status());
        assertEquals(outroCliente.getId(), ((ReservaJson) pelaRecepcao.corpo()).hospede().id());

        assertEquals(400, enviar("POST", "/reservas", recepcao, novaReserva(4, 8, 2, "")).status());
    }

    @Test
    @DisplayName("GET /reservas/{id}: titular e recepção → 200; outro cliente → 403; inexistente → 404")
    void consultarReserva() {
        ReservaJson reserva = criarReservaDoCliente(9);
        String caminho = "/reservas/" + reserva.id();

        assertEquals(200, get(caminho, cliente).status());
        assertEquals(200, get(caminho, recepcao).status());
        assertEquals(403, get(caminho, outroCliente).status());
        assertEquals(404, get("/reservas/999", recepcao).status());
    }

    @Test
    @DisplayName("PUT /reservas/{id} → 200 (recepção); cliente → 403; inexistente → 404")
    void substituirReserva() {
        ReservaJson reserva = criarReservaDoCliente(10);
        LocalDate entrada = LocalDate.now().plusDays(40);
        String corpo = "{\"acomodacaoId\": 3, \"dataCheckIn\": \"" + entrada + "\", \"dataCheckOut\": \""
                + entrada.plusDays(2) + "\", \"quantidadeHospedes\": 4, \"formaPagamento\": \"DINHEIRO\", "
                + "\"observacoes\": \"Mudou para o chalé\", \"status\": \"PENDENTE\"}";

        assertEquals(403, enviar("PUT", "/reservas/" + reserva.id(), cliente, corpo).status());
        assertEquals(404, enviar("PUT", "/reservas/999", recepcao, corpo).status());

        RespostaApi ok = enviar("PUT", "/reservas/" + reserva.id(), recepcao, corpo);
        assertEquals(200, ok.status());
        ReservaJson alterada = (ReservaJson) ok.corpo();
        assertEquals(3, alterada.acomodacaoId());
        assertEquals("PENDENTE", alterada.status());
        assertEquals(reserva.codigoLocalizador(), alterada.codigoLocalizador());
        assertEquals(2, alterada.servicos().size(), "PUT preserva os serviços contratados");
    }

    @Test
    @DisplayName("DELETE /reservas/{id} → 204 e depois GET → 404; auditoria registra cadastro e exclusão")
    void removerReserva() {
        ReservaJson reserva = criarReservaDoCliente(11);
        String caminho = "/reservas/" + reserva.id();

        assertEquals(403, enviar("DELETE", caminho, cliente, null).status());
        RespostaApi removida = enviar("DELETE", caminho, recepcao, null);
        assertEquals(204, removida.status());
        assertNull(removida.corpo());
        assertEquals(404, get(caminho, recepcao).status());
        assertEquals(404, enviar("DELETE", caminho, recepcao, null).status());

        assertEquals(OperacaoAuditada.EXCLUSAO, auditoria.recentes().get(0).operacao());
        assertEquals(OperacaoAuditada.CADASTRO, auditoria.recentes().get(1).operacao());
        assertEquals(200, get("/auditoria", recepcao).status());
        assertEquals(403, get("/auditoria", cliente).status());
    }

    @Test
    @DisplayName("GET /reservas?status= filtra; status inválido → 400")
    void filtrarPorStatus() {
        criarReservaDoCliente(12);
        RespostaApi confirmadas = api.despachar(RequisicaoApi.de("GET", "/reservas").parametro("status", "confirmada")
                .sessao(new SessaoFalsa(recepcao)).criar());
        assertEquals(1, ((List<?>) confirmadas.corpo()).size());

        RespostaApi pendentes = api.despachar(RequisicaoApi.de("GET", "/reservas").parametro("status", "PENDENTE")
                .sessao(new SessaoFalsa(recepcao)).criar());
        assertEquals(0, ((List<?>) pendentes.corpo()).size());

        RespostaApi invalido = api.despachar(RequisicaoApi.de("GET", "/reservas").parametro("status", "PERDIDA")
                .sessao(new SessaoFalsa(recepcao)).criar());
        assertEquals(400, invalido.status());
    }

    // ---------------------------------------------------------------- relacionamentos

    @Test
    @DisplayName("Relacionamentos: /reservas/{id}/servicos (1:N), /reservas/{id}/hospede e /hospedes/{id}/reservas (1:N)")
    void relacionamentos() {
        ReservaJson primeira = criarReservaDoCliente(13);
        criarReservaDoCliente(20);

        assertEquals(2, ((List<?>) get("/reservas/" + primeira.id() + "/servicos", cliente).corpo()).size());
        assertEquals(200, get("/reservas/" + primeira.id() + "/hospede", cliente).status());

        RespostaApi doCliente = get("/hospedes/" + cliente.getId() + "/reservas", cliente);
        assertEquals(200, doCliente.status());
        assertEquals(2, ((List<?>) doCliente.corpo()).size());

        assertEquals(403, get("/hospedes/" + cliente.getId() + "/reservas", outroCliente).status());
        assertEquals(200, get("/hospedes/" + cliente.getId(), recepcao).status());
        assertEquals(404, get("/hospedes/999", recepcao).status());
    }

    // ---------------------------------------------------------------- automação: check-in

    @Test
    @DisplayName("POST /reservas/{id}/checkin → 200 com PIN; repetição é idempotente; outro cliente → 403")
    void checkIn() {
        ReservaJson reserva = criarReservaDoCliente(0);
        String caminho = "/reservas/" + reserva.id() + "/checkin";

        assertEquals(403, enviar("POST", caminho, outroCliente, "{}").status());

        RespostaApi primeira = enviar("POST", caminho, cliente, "{}");
        assertEquals(200, primeira.status());
        CheckInJson resultado = (CheckInJson) primeira.corpo();
        assertFalse(resultado.jaRealizado());
        assertNotNull(resultado.pinAcesso());
        assertEquals("CHECKIN_ATIVO", resultado.reserva().status());

        CheckInJson repetido = (CheckInJson) enviar("POST", caminho, cliente, "{}").corpo();
        assertTrue(repetido.jaRealizado());
        assertEquals(404, enviar("POST", "/reservas/999/checkin", recepcao, "{}").status());
    }

    @Test
    @DisplayName("GET / → índice da API com links (HATEOAS)")
    void indice() {
        RespostaApi indice = get("/", null);
        assertEquals(200, indice.status());
        assertTrue(Json.escrever(indice.corpo()).contains("/api/reservas"));
    }
}
