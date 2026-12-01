package api.representacao;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Corpo padronizado das respostas de erro da API.
 */
public record ErroJson(int status, String erro, String mensagem, String caminho, String instante) {

    private static final Map<Integer, String> DESCRICOES = Map.ofEntries(
            Map.entry(400, "Bad Request"),
            Map.entry(401, "Unauthorized"),
            Map.entry(403, "Forbidden"),
            Map.entry(404, "Not Found"),
            Map.entry(405, "Method Not Allowed"),
            Map.entry(409, "Conflict"),
            Map.entry(413, "Payload Too Large"),
            Map.entry(415, "Unsupported Media Type"),
            Map.entry(500, "Internal Server Error"));

    public static ErroJson de(int status, String mensagem, String caminho) {
        String agora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        return new ErroJson(status, DESCRICOES.getOrDefault(status, "Error"), mensagem, caminho, agora);
    }
}
