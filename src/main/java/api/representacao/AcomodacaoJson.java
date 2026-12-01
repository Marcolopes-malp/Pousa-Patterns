package api.representacao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import model.Acomodacao;

/**
 * Representação JSON de uma acomodação do catálogo.
 */
public record AcomodacaoJson(int id, String nome, String tipo, String descricao, int capacidadePessoas,
                             double valorDiaria, int vagas, double avaliacao, int totalAvaliacoes,
                             String imagemUrl, String comodidades, Map<String, String> links) {

    public static AcomodacaoJson de(Acomodacao a, String prefixo) {
        Map<String, String> links = Links.com(prefixo).link("self", "/acomodacoes/" + a.getId()).mapa();
        return new AcomodacaoJson(a.getId(), a.getNome(), a.getTipo(), a.getDescricao(), a.getCapacidadePessoas(),
                Valores.duasCasas(a.getValorDiaria()), a.getVagasRestantes(), a.getAvaliacao(), a.getTotalAvaliacoes(),
                a.getImagemUrl(), a.getComodidades(), links);
    }

    public static List<AcomodacaoJson> de(List<Acomodacao> acomodacoes, String prefixo) {
        List<AcomodacaoJson> lista = new ArrayList<>();
        for (Acomodacao a : acomodacoes) {
            lista.add(de(a, prefixo));
        }
        return lista;
    }
}
