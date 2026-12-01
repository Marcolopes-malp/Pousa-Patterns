package service;

/**
 * Sinaliza que um recurso (reserva, hóspede, acomodação) não existe.
 *
 * Estende {@link IllegalArgumentException} para continuar substituível onde o código legado
 * já tratava "não encontrado" como argumento inválido (Liskov), enquanto a API REST
 * consegue distingui-la e responder HTTP 404 em vez de 400.
 */
public class RecursoNaoEncontradoException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
