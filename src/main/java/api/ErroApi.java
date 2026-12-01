package api;

/**
 * Erro de protocolo HTTP com status explícito (401, 403, 413, 415...).
 * Lançado pelos recursos e decorators e convertido em resposta JSON pelo {@link RoteadorApi}.
 */
public class ErroApi extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;

    public ErroApi(int status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public int status() {
        return status;
    }

    public static ErroApi naoAutenticado() {
        return new ErroApi(401, "Autenticação necessária. Faça login em POST /api/sessao.");
    }

    public static ErroApi proibido(String mensagem) {
        return new ErroApi(403, mensagem);
    }
}
