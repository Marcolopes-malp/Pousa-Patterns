package api;

import java.util.Optional;
import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import model.Hospede;

/**
 * Adaptador da {@link SessaoApi} para a {@link HttpSession} do Tomcat.
 * Usa os mesmos atributos das telas JSP ("usuarioLogado" e "csrfToken"),
 * então quem faz login pela API também fica logado no site, e vice-versa.
 */
public class SessaoHttp implements SessaoApi {

    private static final String USUARIO = "usuarioLogado";

    private final HttpServletRequest request;

    public SessaoHttp(HttpServletRequest request) {
        this.request = request;
    }

    @Override
    public Optional<Hospede> usuarioLogado() {
        HttpSession sessao = request.getSession(false);
        if (sessao == null) {
            return Optional.empty();
        }
        Object usuario = sessao.getAttribute(USUARIO);
        return usuario instanceof Hospede hospede ? Optional.of(hospede) : Optional.empty();
    }

    @Override
    public void iniciar(Hospede usuario) {
        request.getSession(true);
        request.changeSessionId();
        HttpSession sessao = request.getSession();
        sessao.setAttribute(USUARIO, usuario);
        sessao.setAttribute("csrfToken", UUID.randomUUID().toString());
    }

    @Override
    public void encerrar() {
        HttpSession sessao = request.getSession(false);
        if (sessao != null) {
            sessao.invalidate();
        }
    }
}
