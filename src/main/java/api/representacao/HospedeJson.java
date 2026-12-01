package api.representacao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import model.Hospede;

/**
 * Representação JSON de um hóspede. A senha (hash) nunca é exposta.
 */
public record HospedeJson(int id, String nomeCompleto, String cpf, String email, String telefone,
                          String cidadeOrigem, String perfil, Map<String, String> links) {

    public static HospedeJson de(Hospede h, String prefixo) {
        Map<String, String> links = Links.com(prefixo)
                .link("self", "/hospedes/" + h.getId())
                .link("reservas", "/hospedes/" + h.getId() + "/reservas")
                .mapa();
        return new HospedeJson(h.getId(), h.getNomeCompleto(), h.getCpf(), h.getEmail(), h.getTelefone(),
                h.getCidadeOrigem(), h.getPerfil(), links);
    }

    public static List<HospedeJson> de(List<Hospede> hospedes, String prefixo) {
        List<HospedeJson> lista = new ArrayList<>();
        for (Hospede h : hospedes) {
            lista.add(de(h, prefixo));
        }
        return lista;
    }

    /**
     * Resumo do titular embutido na representação da reserva.
     */
    public record Resumo(int id, String nomeCompleto, String email, String link) {

        public static Resumo de(Hospede h, String prefixo) {
            if (h == null) {
                return null;
            }
            return new Resumo(h.getId(), h.getNomeCompleto(), h.getEmail(), prefixo + "/hospedes/" + h.getId());
        }
    }
}
