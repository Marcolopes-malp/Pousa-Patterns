package api.representacao;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Monta os links (HATEOAS) que ligam um recurso aos recursos relacionados.
 */
public final class Links {

    private final String prefixo;
    private final Map<String, String> links = new LinkedHashMap<>();

    private Links(String prefixo) {
        this.prefixo = prefixo;
    }

    public static Links com(String prefixo) {
        return new Links(prefixo);
    }

    public Links link(String relacao, String caminho) {
        links.put(relacao, prefixo + caminho);
        return this;
    }

    public Map<String, String> mapa() {
        return new LinkedHashMap<>(links);
    }
}
