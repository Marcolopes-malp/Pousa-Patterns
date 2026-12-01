package suporte;

import api.SessaoApi;
import java.util.Optional;
import model.Hospede;

/**
 * Sessão em memória para testar a API sem servidor.
 */
public class SessaoFalsa implements SessaoApi {

    private Hospede usuario;

    public SessaoFalsa() {
    }

    public SessaoFalsa(Hospede usuario) {
        this.usuario = usuario;
    }

    @Override
    public Optional<Hospede> usuarioLogado() {
        return Optional.ofNullable(usuario);
    }

    @Override
    public void iniciar(Hospede novoUsuario) {
        this.usuario = novoUsuario;
    }

    @Override
    public void encerrar() {
        this.usuario = null;
    }
}
