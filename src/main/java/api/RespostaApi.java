package api;

import api.representacao.ErroJson;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resposta HTTP produzida por um recurso da API: status, corpo (serializado em JSON) e cabeçalhos.
 */
public final class RespostaApi {

    private final int status;
    private final Object corpo;
    private final Map<String, String> cabecalhos;

    private RespostaApi(int status, Object corpo, Map<String, String> cabecalhos) {
        this.status = status;
        this.corpo = corpo;
        this.cabecalhos = cabecalhos;
    }

    /** 200 OK. */
    public static RespostaApi ok(Object corpo) {
        return new RespostaApi(200, corpo, new LinkedHashMap<>());
    }

    /** 201 Created, com o cabeçalho Location apontando para o recurso criado. */
    public static RespostaApi criado(Object corpo, String localizacao) {
        return new RespostaApi(201, corpo, new LinkedHashMap<>()).comCabecalho("Location", localizacao);
    }

    /** 204 No Content. */
    public static RespostaApi semConteudo() {
        return new RespostaApi(204, null, new LinkedHashMap<>());
    }

    /** Resposta de erro padronizada em JSON. */
    public static RespostaApi falha(int status, String mensagem, String caminho) {
        return new RespostaApi(status, ErroJson.de(status, mensagem, caminho), new LinkedHashMap<>());
    }

    public RespostaApi comCabecalho(String nome, String valor) {
        Map<String, String> copia = new LinkedHashMap<>(cabecalhos);
        copia.put(nome, valor);
        return new RespostaApi(status, corpo, copia);
    }

    public int status() {
        return status;
    }

    public Object corpo() {
        return corpo;
    }

    public Map<String, String> cabecalhos() {
        return Map.copyOf(cabecalhos);
    }

    public String cabecalho(String nome) {
        return cabecalhos.get(nome);
    }
}
