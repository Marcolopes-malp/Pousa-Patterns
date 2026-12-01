package api;

import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import service.RecursoNaoEncontradoException;

/**
 * Roteador da API REST: associa (verbo HTTP + caminho) a um {@link ManipuladorRota}
 * e traduz exceções em respostas HTTP padronizadas.
 *
 * <ul>
 *   <li>caminho inexistente → 404; caminho existente com verbo não suportado → 405 + cabeçalho Allow</li>
 *   <li>POST/PUT sem {@code Content-Type: application/json} → 415</li>
 *   <li>JSON malformado ou dados inválidos → 400; recurso inexistente → 404</li>
 *   <li>regra de negócio violada (ex.: sem vagas, transição de status inválida) → 409</li>
 *   <li>sem login → 401; sem permissão → 403; erro inesperado → 500 (sem detalhes internos)</li>
 * </ul>
 */
public class RoteadorApi {

    private static final Logger LOGGER = Logger.getLogger(RoteadorApi.class.getName());
    private static final Set<String> METODOS_COM_CORPO = Set.of("POST", "PUT");

    private final List<Rota> rotas = new ArrayList<>();

    public RoteadorApi get(String padrao, ManipuladorRota manipulador) {
        return registrar("GET", padrao, manipulador);
    }

    public RoteadorApi post(String padrao, ManipuladorRota manipulador) {
        return registrar("POST", padrao, manipulador);
    }

    public RoteadorApi put(String padrao, ManipuladorRota manipulador) {
        return registrar("PUT", padrao, manipulador);
    }

    public RoteadorApi delete(String padrao, ManipuladorRota manipulador) {
        return registrar("DELETE", padrao, manipulador);
    }

    private RoteadorApi registrar(String metodo, String padrao, ManipuladorRota manipulador) {
        rotas.add(Rota.de(metodo, padrao, manipulador));
        return this;
    }

    public RespostaApi despachar(RequisicaoApi requisicao) {
        try {
            return encaminhar(requisicao);
        } catch (ErroApi e) {
            return falha(requisicao, e.status(), e.getMessage());
        } catch (RecursoNaoEncontradoException e) {
            return falha(requisicao, 404, e.getMessage());
        } catch (JsonParseException e) {
            return falha(requisicao, 400, "JSON inválido: verifique a sintaxe e os tipos dos campos.");
        } catch (IllegalArgumentException e) {
            return falha(requisicao, 400, e.getMessage());
        } catch (IllegalStateException e) {
            return falha(requisicao, 409, e.getMessage());
        } catch (SecurityException e) {
            return falha(requisicao, 403, e.getMessage());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Erro inesperado na API: " + requisicao.metodo() + " " + requisicao.caminho(), e);
            return falha(requisicao, 500, "Erro interno ao processar a requisição.");
        }
    }

    private RespostaApi encaminhar(RequisicaoApi requisicao) throws Exception {
        Set<String> metodosDoCaminho = new TreeSet<>();
        for (Rota rota : rotas) {
            Optional<Map<String, String>> variaveis = rota.casar(requisicao.caminho());
            if (variaveis.isEmpty()) {
                continue;
            }
            if (!rota.metodo().equals(requisicao.metodo())) {
                metodosDoCaminho.add(rota.metodo());
                continue;
            }
            exigirJson(requisicao);
            return rota.manipulador().tratar(requisicao.comVariaveis(variaveis.get()));
        }
        if (metodosDoCaminho.isEmpty()) {
            return falha(requisicao, 404, "Recurso não encontrado: " + requisicao.caminho());
        }
        return falha(requisicao, 405, "Método " + requisicao.metodo() + " não suportado neste recurso.")
                .comCabecalho("Allow", String.join(", ", metodosDoCaminho));
    }

    private static void exigirJson(RequisicaoApi requisicao) {
        if (METODOS_COM_CORPO.contains(requisicao.metodo()) && !requisicao.corpoEhJson()) {
            throw new ErroApi(415, "Envie o cabeçalho 'Content-Type: application/json'.");
        }
    }

    private static RespostaApi falha(RequisicaoApi requisicao, int status, String mensagem) {
        return RespostaApi.falha(status, mensagem, requisicao.prefixo() + requisicao.caminho());
    }

    /**
     * Rota registrada: verbo + expressão regular gerada a partir de um padrão como "/reservas/{id}".
     */
    private record Rota(String metodo, Pattern expressao, List<String> variaveis, ManipuladorRota manipulador) {

        private static final Pattern VARIAVEL = Pattern.compile("\\{(\\w+)}");

        static Rota de(String metodo, String padrao, ManipuladorRota manipulador) {
            List<String> nomes = new ArrayList<>();
            Matcher m = VARIAVEL.matcher(padrao);
            StringBuilder regex = new StringBuilder("^");
            int inicio = 0;
            while (m.find()) {
                regex.append(Pattern.quote(padrao.substring(inicio, m.start()))).append("(\\d{1,9})");
                nomes.add(m.group(1));
                inicio = m.end();
            }
            regex.append(Pattern.quote(padrao.substring(inicio))).append("$");
            return new Rota(metodo, Pattern.compile(regex.toString()), List.copyOf(nomes), manipulador);
        }

        Optional<Map<String, String>> casar(String caminho) {
            Matcher m = expressao.matcher(caminho);
            if (!m.matches()) {
                return Optional.empty();
            }
            Map<String, String> valores = new LinkedHashMap<>();
            for (int i = 0; i < variaveis.size(); i++) {
                valores.put(variaveis.get(i), m.group(i + 1));
            }
            return Optional.of(valores);
        }
    }
}
