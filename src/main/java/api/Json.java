package api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * Ponto único de conversão Objeto ⇄ JSON da API (biblioteca Gson).
 */
public final class Json {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Json() {
    }

    public static String escrever(Object objeto) {
        return GSON.toJson(objeto);
    }

    /**
     * @throws com.google.gson.JsonParseException quando o texto não é um JSON compatível com o tipo
     */
    public static <T> T ler(String json, Class<T> tipo) {
        return GSON.fromJson(json, tipo);
    }
}
