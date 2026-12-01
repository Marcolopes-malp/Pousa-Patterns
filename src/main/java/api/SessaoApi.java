package api;

import java.util.Optional;
import model.Hospede;

/**
 * Abstração da sessão do usuário para a API REST (DIP): os recursos não conhecem
 * {@code HttpSession}. Em produção é implementada por {@link SessaoHttp}; nos testes, por uma sessão falsa.
 */
public interface SessaoApi {

    Optional<Hospede> usuarioLogado();

    /**
     * Autentica o usuário na sessão, trocando o identificador da sessão (mitiga session fixation).
     */
    void iniciar(Hospede usuario);

    void encerrar();
}
