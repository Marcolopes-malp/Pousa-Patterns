package api.recurso;

import api.ErroApi;
import api.RequisicaoApi;
import api.RespostaApi;
import api.representacao.HospedeJson;
import dao.HospedeRepositorio;
import model.Hospede;

/**
 * Recurso REST {@code /api/sessao}: login (POST), usuário atual (GET) e logout (DELETE).
 * Usa a mesma sessão HTTP das telas JSP, com troca de ID de sessão no login.
 */
public class SessaoRecurso {

    private final HospedeRepositorio hospedes;

    public SessaoRecurso(HospedeRepositorio hospedes) {
        this.hospedes = hospedes;
    }

    /** POST /sessao  {"email": "...", "senha": "..."} */
    public RespostaApi entrar(RequisicaoApi req) throws Exception {
        Credenciais credenciais = req.corpo(Credenciais.class);
        if (credenciais.email() == null || credenciais.senha() == null) {
            throw new IllegalArgumentException("Informe 'email' e 'senha'.");
        }
        Hospede usuario = hospedes.autenticar(credenciais.email(), credenciais.senha());
        if (usuario == null) {
            throw new ErroApi(401, "E-mail ou senha incorretos.");
        }
        usuario.setSenha(null);
        req.sessao().iniciar(usuario);
        return RespostaApi.ok(HospedeJson.de(usuario, req.prefixo()));
    }

    /** GET /sessao */
    public RespostaApi atual(RequisicaoApi req) {
        return RespostaApi.ok(HospedeJson.de(req.usuarioObrigatorio(), req.prefixo()));
    }

    /** DELETE /sessao */
    public RespostaApi sair(RequisicaoApi req) {
        req.sessao().encerrar();
        return RespostaApi.semConteudo();
    }

    /** Corpo JSON do login. */
    public record Credenciais(String email, String senha) {
    }
}
