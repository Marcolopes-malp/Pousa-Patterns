package api;

import api.decorator.ExigeAutenticacao;
import api.decorator.ExigeRecepcao;
import api.recurso.AcomodacaoRecurso;
import api.recurso.HospedeRecurso;
import api.recurso.ReservaRecurso;
import api.recurso.SessaoRecurso;
import dao.AcomodacaoRepositorio;
import dao.HospedeRepositorio;
import dao.decorator.RegistroAuditoria;
import java.util.LinkedHashMap;
import java.util.Map;
import service.ReservaService;

/**
 * Tabela de rotas da API REST. Cada rota protegida é DECORADA com a regra de acesso:
 * {@code autenticado(...)} → exige login; {@code recepcao(...)} → exige perfil RECEPCAO.
 */
public final class ConfiguracaoApi {

    private ConfiguracaoApi() {
    }

    public static RoteadorApi criarRoteador(ReservaService reservaService, HospedeRepositorio hospedes,
                                            AcomodacaoRepositorio acomodacoes, RegistroAuditoria auditoria) {
        ReservaRecurso reservas = new ReservaRecurso(reservaService, hospedes);
        HospedeRecurso hospedesRecurso = new HospedeRecurso(hospedes, reservaService);
        AcomodacaoRecurso catalogo = new AcomodacaoRecurso(acomodacoes);
        SessaoRecurso sessao = new SessaoRecurso(hospedes);

        return new RoteadorApi()
                .get("/", ConfiguracaoApi::indice)

                .post("/sessao", sessao::entrar)
                .get("/sessao", autenticado(sessao::atual))
                .delete("/sessao", autenticado(sessao::sair))

                .get("/acomodacoes", catalogo::listar)
                .get("/acomodacoes/{id}", catalogo::buscar)

                .get("/reservas", recepcao(reservas::listar))
                .post("/reservas", autenticado(reservas::criar))
                .get("/reservas/{id}", autenticado(reservas::buscar))
                .put("/reservas/{id}", recepcao(reservas::substituir))
                .delete("/reservas/{id}", recepcao(reservas::remover))
                .get("/reservas/{id}/servicos", autenticado(reservas::servicos))
                .get("/reservas/{id}/hospede", autenticado(reservas::hospede))
                .post("/reservas/{id}/checkin", autenticado(reservas::checkIn))

                .get("/hospedes", recepcao(hospedesRecurso::listar))
                .get("/hospedes/{id}", autenticado(hospedesRecurso::buscar))
                .get("/hospedes/{id}/reservas", autenticado(hospedesRecurso::reservas))

                .get("/auditoria", recepcao(req -> RespostaApi.ok(auditoria.recentes())));
    }

    private static ManipuladorRota autenticado(ManipuladorRota rota) {
        return new ExigeAutenticacao(rota);
    }

    private static ManipuladorRota recepcao(ManipuladorRota rota) {
        return new ExigeRecepcao(rota);
    }

    /** GET /api — ponto de entrada com links para os recursos (HATEOAS). */
    private static RespostaApi indice(RequisicaoApi req) {
        Map<String, String> links = new LinkedHashMap<>();
        links.put("sessao", req.prefixo() + "/sessao");
        links.put("acomodacoes", req.prefixo() + "/acomodacoes");
        links.put("reservas", req.prefixo() + "/reservas");
        links.put("hospedes", req.prefixo() + "/hospedes");
        links.put("auditoria", req.prefixo() + "/auditoria");

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("api", "Pousada Paradiso - API REST");
        corpo.put("versao", "2.0 (M2)");
        corpo.put("links", links);
        return RespostaApi.ok(corpo);
    }
}
