package api;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import model.Hospede;

/**
 * Requisição HTTP já desacoplada da Servlet API: método, caminho, corpo, parâmetros,
 * variáveis de caminho ({id}) e sessão. Imutável; criada pelo {@link Montador} (Builder).
 */
public final class RequisicaoApi {

    private final String metodo;
    private final String caminho;
    private final String tipoConteudo;
    private final String corpo;
    private final String prefixo;
    private final Map<String, String> parametros;
    private final Map<String, String> variaveis;
    private final SessaoApi sessao;

    private RequisicaoApi(String metodo, String caminho, String tipoConteudo, String corpo, String prefixo,
                          Map<String, String> parametros, Map<String, String> variaveis, SessaoApi sessao) {
        this.metodo = metodo;
        this.caminho = caminho;
        this.tipoConteudo = tipoConteudo;
        this.corpo = corpo;
        this.prefixo = prefixo;
        this.parametros = Map.copyOf(parametros);
        this.variaveis = Map.copyOf(variaveis);
        this.sessao = sessao;
    }

    public static Montador de(String metodo, String caminho) {
        return new Montador(metodo, caminho);
    }

    /** Cópia desta requisição com as variáveis extraídas do caminho pelo roteador. */
    RequisicaoApi comVariaveis(Map<String, String> variaveisDoCaminho) {
        return new RequisicaoApi(metodo, caminho, tipoConteudo, corpo, prefixo, parametros, variaveisDoCaminho, sessao);
    }

    public String metodo() {
        return metodo;
    }

    public String caminho() {
        return caminho;
    }

    /** Prefixo público da API (ex.: "/api"), usado para montar links e o cabeçalho Location. */
    public String prefixo() {
        return prefixo;
    }

    public SessaoApi sessao() {
        return sessao;
    }

    public Optional<Hospede> usuario() {
        return sessao.usuarioLogado();
    }

    public Hospede usuarioObrigatorio() {
        return sessao.usuarioLogado().orElseThrow(ErroApi::naoAutenticado);
    }

    public int idDoCaminho(String nome) {
        String valor = variaveis.get(nome);
        if (valor == null) {
            throw new IllegalArgumentException("Parâmetro de caminho ausente: " + nome);
        }
        return Integer.parseInt(valor);
    }

    public Optional<String> parametro(String nome) {
        return Optional.ofNullable(parametros.get(nome)).filter(v -> !v.isBlank());
    }

    public boolean corpoEhJson() {
        return tipoConteudo != null && tipoConteudo.toLowerCase(Locale.ROOT).startsWith("application/json");
    }

    /**
     * Converte o corpo JSON no tipo pedido. Corpo ausente resulta em HTTP 400.
     */
    public <T> T corpo(Class<T> tipo) {
        if (corpo == null || corpo.isBlank()) {
            throw new IllegalArgumentException("O corpo da requisição (JSON) é obrigatório.");
        }
        T convertido = Json.ler(corpo, tipo);
        if (convertido == null) {
            throw new IllegalArgumentException("O corpo da requisição (JSON) é obrigatório.");
        }
        return convertido;
    }

    /**
     * Padrão BUILDER para montar requisições (no servlet e nos testes).
     */
    public static final class Montador {
        private final String metodo;
        private final String caminho;
        private String tipoConteudo;
        private String corpo;
        private String prefixo = "/api";
        private final Map<String, String> parametros = new HashMap<>();
        private SessaoApi sessao = SessaoAnonima.INSTANCIA;

        private Montador(String metodo, String caminho) {
            this.metodo = metodo == null ? "GET" : metodo.toUpperCase(Locale.ROOT);
            this.caminho = caminho == null || caminho.isBlank() ? "/" : caminho;
        }

        public Montador json(String corpoJson) {
            this.tipoConteudo = "application/json";
            this.corpo = corpoJson;
            return this;
        }

        public Montador tipoConteudo(String tipo) {
            this.tipoConteudo = tipo;
            return this;
        }

        public Montador corpo(String conteudo) {
            this.corpo = conteudo;
            return this;
        }

        public Montador prefixo(String prefixoApi) {
            this.prefixo = prefixoApi;
            return this;
        }

        public Montador parametro(String nome, String valor) {
            this.parametros.put(nome, valor);
            return this;
        }

        public Montador sessao(SessaoApi sessaoDoUsuario) {
            this.sessao = sessaoDoUsuario;
            return this;
        }

        public RequisicaoApi criar() {
            return new RequisicaoApi(metodo, caminho, tipoConteudo, corpo, prefixo, parametros, Map.of(), sessao);
        }
    }

    /** Sessão sem usuário, usada quando nenhuma é informada. */
    private enum SessaoAnonima implements SessaoApi {
        INSTANCIA;

        @Override
        public Optional<Hospede> usuarioLogado() {
            return Optional.empty();
        }

        @Override
        public void iniciar(Hospede usuario) {
            throw new UnsupportedOperationException("Sessão anônima não pode ser autenticada.");
        }

        @Override
        public void encerrar() {
            // nada a encerrar
        }
    }
}
