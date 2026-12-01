package api.representacao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import model.Reserva;

/**
 * Representação JSON de uma reserva, com o titular (relacionamento com Hóspede),
 * os serviços (relacionamento 1:N) e links para os sub-recursos.
 */
public record ReservaJson(int id, String codigoLocalizador, String dataCheckIn, String dataCheckOut,
                          int quantidadeHospedes, int acomodacaoId, String tipoQuarto, double valorDiaria,
                          double valorTotal, String status, String formaPagamento, String observacoes,
                          String dataCriacao, HospedeJson.Resumo hospede, List<ServicoJson> servicos,
                          Map<String, String> links) {

    public static ReservaJson de(Reserva r, String prefixo) {
        String self = "/reservas/" + r.getId();
        Links links = Links.com(prefixo)
                .link("self", self)
                .link("servicos", self + "/servicos")
                .link("hospede", self + "/hospede")
                .link("checkin", self + "/checkin");
        if (r.getAcomodacaoId() > 0) {
            links.link("acomodacao", "/acomodacoes/" + r.getAcomodacaoId());
        }
        return new ReservaJson(r.getId(), r.getCodigoLocalizador(), r.getDataCheckIn(), r.getDataCheckOut(),
                r.getQuantidadeHospedes(), r.getAcomodacaoId(), r.getTipoQuarto(),
                Valores.duasCasas(r.getValorDiaria()), Valores.duasCasas(r.getValorTotal()), r.getStatus(),
                r.getFormaPagamento(), r.getObservacoes(), r.getDataCriacao(),
                HospedeJson.Resumo.de(r.getHospede(), prefixo), ServicoJson.de(r.getServicos()), links.mapa());
    }

    public static List<ReservaJson> de(List<Reserva> reservas, String prefixo) {
        List<ReservaJson> lista = new ArrayList<>();
        for (Reserva r : reservas) {
            lista.add(de(r, prefixo));
        }
        return lista;
    }
}
