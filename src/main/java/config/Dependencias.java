package config;

import dao.AcomodacaoDAO;
import dao.AcomodacaoRepositorio;
import dao.HospedeDAO;
import dao.HospedeRepositorio;
import dao.ReservaDAO;
import dao.ReservaRepositorio;
import dao.decorator.AuditoriaReservaRepositorio;
import dao.decorator.LogReservaRepositorio;
import dao.decorator.RegistroAuditoria;
import dao.decorator.ValidacaoReservaRepositorio;
import model.strategy.CalculadoraPreco;
import service.ReservaService;

/**
 * Composition Root (raiz de composição) da aplicação.
 *
 * Único lugar que conhece as classes concretas e "monta" o grafo de objetos.
 * Todo o resto do sistema (Commands, Service, API REST) recebe apenas interfaces — SOLID DIP.
 *
 * É aqui que os DECORATORS são empilhados sobre o DAO JDBC:
 * <pre>
 *   Log  →  Auditoria  →  Validação  →  ReservaDAO (JDBC)
 * </pre>
 */
public final class Dependencias {

    private static final int CAPACIDADE_AUDITORIA = 200;

    private static final RegistroAuditoria AUDITORIA = new RegistroAuditoria(CAPACIDADE_AUDITORIA);
    private static final AcomodacaoRepositorio ACOMODACOES = new AcomodacaoDAO();
    private static final HospedeRepositorio HOSPEDES = new HospedeDAO();
    private static final ReservaRepositorio RESERVAS = decorarRepositorioDeReservas(new ReservaDAO(), AUDITORIA);
    private static final ReservaService RESERVA_SERVICE =
            new ReservaService(RESERVAS, HOSPEDES, ACOMODACOES, new CalculadoraPreco());

    private Dependencias() {
    }

    /**
     * Empilha os decorators sobre qualquer implementação de {@link ReservaRepositorio}.
     * Público para que os testes montem a mesma pilha sobre um repositório em memória.
     */
    public static ReservaRepositorio decorarRepositorioDeReservas(ReservaRepositorio base, RegistroAuditoria auditoria) {
        ReservaRepositorio validado = new ValidacaoReservaRepositorio(base);
        ReservaRepositorio auditado = new AuditoriaReservaRepositorio(validado, auditoria);
        return new LogReservaRepositorio(auditado);
    }

    public static ReservaRepositorio reservas() {
        return RESERVAS;
    }

    public static HospedeRepositorio hospedes() {
        return HOSPEDES;
    }

    public static AcomodacaoRepositorio acomodacoes() {
        return ACOMODACOES;
    }

    public static ReservaService reservaService() {
        return RESERVA_SERVICE;
    }

    public static RegistroAuditoria auditoria() {
        return AUDITORIA;
    }
}
