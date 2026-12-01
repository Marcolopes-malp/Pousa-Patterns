package api;

import config.Dependencias;
import java.io.IOException;
import java.io.Reader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * Ponto de entrada HTTP da API REST, mapeado em {@code /api/*} no web.xml.
 *
 * Adapta a Servlet API para {@link RequisicaoApi}/{@link RespostaApi} e delega ao {@link RoteadorApi},
 * que não depende de servlet (por isso a API inteira é testável sem subir o Tomcat).
 */
public class ApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int LIMITE_CORPO = 64 * 1024;

    private transient RoteadorApi roteador;

    @Override
    public void init() {
        roteador = ConfiguracaoApi.criarRoteador(Dependencias.reservaService(), Dependencias.hospedes(),
                Dependencias.acomodacoes(), Dependencias.auditoria());
    }

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        String prefixo = request.getContextPath() + request.getServletPath();
        String caminho = normalizar(request.getPathInfo());

        RespostaApi resposta;
        try {
            resposta = roteador.despachar(montarRequisicao(request, prefixo, caminho));
        } catch (ErroApi e) {
            resposta = RespostaApi.falha(e.status(), e.getMessage(), prefixo + caminho);
        }
        escrever(resposta, response);
    }

    private static RequisicaoApi montarRequisicao(HttpServletRequest request, String prefixo, String caminho)
            throws IOException {
        RequisicaoApi.Montador montador = RequisicaoApi.de(request.getMethod(), caminho)
                .prefixo(prefixo)
                .tipoConteudo(request.getContentType())
                .corpo(lerCorpo(request))
                .sessao(new SessaoHttp(request));
        adicionarParametros(montador, request.getQueryString());
        return montador.criar();
    }

    /** Lê o corpo com limite de tamanho (HTTP 413 acima de 64 KB). */
    private static String lerCorpo(HttpServletRequest request) throws IOException {
        StringBuilder corpo = new StringBuilder();
        char[] bloco = new char[4096];
        Reader leitor = request.getReader();
        int lidos;
        while ((lidos = leitor.read(bloco)) != -1) {
            corpo.append(bloco, 0, lidos);
            if (corpo.length() > LIMITE_CORPO) {
                throw new ErroApi(413, "O corpo da requisição excede o limite de 64 KB.");
            }
        }
        return corpo.toString();
    }

    /** Lê a query string manualmente para não consumir corpos de formulário. */
    private static void adicionarParametros(RequisicaoApi.Montador montador, String queryString) {
        if (queryString == null || queryString.isEmpty()) {
            return;
        }
        for (String par : queryString.split("&")) {
            int igual = par.indexOf('=');
            String nome = igual < 0 ? par : par.substring(0, igual);
            String valor = igual < 0 ? "" : par.substring(igual + 1);
            montador.parametro(decodificar(nome), decodificar(valor));
        }
    }

    private static String decodificar(String texto) {
        try {
            return URLDecoder.decode(texto, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return texto;
        }
    }

    private static String normalizar(String caminho) {
        if (caminho == null || caminho.isEmpty() || "/".equals(caminho)) {
            return "/";
        }
        return caminho.endsWith("/") ? caminho.substring(0, caminho.length() - 1) : caminho;
    }

    private static void escrever(RespostaApi resposta, HttpServletResponse response) throws IOException {
        response.setStatus(resposta.status());
        resposta.cabecalhos().forEach(response::setHeader);
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");
        if (resposta.corpo() == null) {
            return;
        }
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(Json.escrever(resposta.corpo()));
    }
}
