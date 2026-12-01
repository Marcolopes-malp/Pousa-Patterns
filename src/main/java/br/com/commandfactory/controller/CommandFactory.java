package br.com.commandfactory.controller;

import config.Dependencias;
import dao.AcomodacaoRepositorio;
import dao.HospedeRepositorio;
import dao.ReservaRepositorio;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import service.ReservaService;

/**
 * Padrão de Projeto GoF: FACTORY METHOD (CommandFactory).
 * Registro centralizado e explícito de todos os Commands suportados pela aplicação.
 * Substitui o despacho reflexivo dinâmico por um mapeamento tipado, seguro e determinístico (Tarefa A2).
 */
public class CommandFactory {

    private static final String ACAO_PADRAO = "consultatodos";
    private static final Map<String, Supplier<ICommand>> COMANDOS;

    static {
        Map<String, Supplier<ICommand>> map = new HashMap<>();

        // Injeção de dependências (SOLID - DIP): cada Command recebe as abstrações de que precisa,
        // montadas uma única vez pela raiz de composição config.Dependencias.
        ReservaService reservaService = Dependencias.reservaService();
        ReservaRepositorio reservas = Dependencias.reservas();
        HospedeRepositorio hospedes = Dependencias.hospedes();
        AcomodacaoRepositorio acomodacoes = Dependencias.acomodacoes();

        // Navegação e Catálogo
        map.put(ACAO_PADRAO, () -> new ConsultaTodosReservaAction(acomodacoes));
        map.put("novareserva", () -> new NovaReservaAction(acomodacoes));
        map.put("consultabyid", () -> new ConsultaByIdReservaAction(reservaService));

        // Operações de Reserva
        map.put("cadastra", () -> new CadastraReservaAction(hospedes, acomodacoes, reservas, reservaService));
        map.put("edita", () -> new EditaReservaAction(reservaService, acomodacoes));
        map.put("atualiza", () -> new AtualizaReservaAction(hospedes, acomodacoes, reservas, reservaService));
        map.put("deleta", () -> new DeletaReservaAction(reservaService));
        map.put("processarcheckinautomatico", () -> new ProcessarCheckInAutomaticoReservaAction(reservaService));

        // Área do Cliente
        map.put("minhasreservas", () -> new MinhasReservasAction(reservaService));
        map.put("login", LoginReservaAction::new);
        map.put("logincliente", () -> new LoginClienteAction(hospedes));
        map.put("cadastro", CadastroReservaAction::new);
        map.put("cadastracliente", () -> new CadastraClienteAction(hospedes));
        map.put("logoutcliente", LogoutClienteAction::new);

        // Painel Administrativo / Recepção
        map.put("admin", () -> new AdminReservaAction(reservaService));
        map.put("cadastromanual", CadastroManualReservaAction::new);

        COMANDOS = Collections.unmodifiableMap(map);
    }

    /**
     * Obtém uma nova instância do Command correspondente à ação solicitada.
     *
     * @param nomeAcao Nome do comando enviado por parâmetro na requisição.
     * @return Instância de ICommand ou null caso o comando não seja reconhecido.
     */
    public static ICommand criarComando(String nomeAcao) {
        if (nomeAcao == null || nomeAcao.trim().isEmpty()) {
            return COMANDOS.get(ACAO_PADRAO).get();
        }
        Supplier<ICommand> supplier = COMANDOS.get(nomeAcao.trim().toLowerCase());
        return (supplier != null) ? supplier.get() : null;
    }

    /**
     * Verifica se o comando informado está registrado na fábrica.
     */
    public static boolean existeComando(String nomeAcao) {
        if (nomeAcao == null) return false;
        return COMANDOS.containsKey(nomeAcao.trim().toLowerCase());
    }
}
