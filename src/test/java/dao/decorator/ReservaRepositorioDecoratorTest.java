package dao.decorator;

import config.Dependencias;
import dao.ReservaRepositorio;
import java.util.ArrayList;
import java.util.List;
import model.Reserva;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import suporte.ReservaRepositorioEmMemoria;
import suporte.Reservas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes do padrão DECORATOR aplicado ao repositório de reservas.
 * Todos rodam sem banco de dados, sobre um repositório em memória (graças ao DIP).
 */
class ReservaRepositorioDecoratorTest {

    private ReservaRepositorioEmMemoria base;
    private RegistroAuditoria auditoria;
    private List<String> linhasDeLog;

    @BeforeEach
    void preparar() {
        base = new ReservaRepositorioEmMemoria();
        auditoria = new RegistroAuditoria(10);
        linhasDeLog = new ArrayList<>();
    }

    // ---------------------------------------------------------------- Validação

    @Test
    @DisplayName("Decorator de Validação: reserva válida passa e é gravada no repositório decorado")
    void validacaoDeixaPassarReservaValida() throws Exception {
        ReservaRepositorio repositorio = new ValidacaoReservaRepositorio(base);

        int id = repositorio.cadastrar(Reservas.valida());

        assertTrue(id > 0);
        assertEquals(1, base.quantidade());
    }

    @Test
    @DisplayName("Decorator de Validação: período invertido é barrado antes de chegar ao repositório")
    void validacaoBarraPeriodoInvertido() {
        ReservaRepositorio repositorio = new ValidacaoReservaRepositorio(base);
        Reserva invalida = Reservas.valida();
        invalida.setDataCheckOut(invalida.getDataCheckIn());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class, () -> repositorio.cadastrar(invalida));

        assertTrue(erro.getMessage().contains("check-out"));
        assertEquals(0, base.chamadas(), "O repositório decorado não deve ser chamado");
    }

    @Test
    @DisplayName("Decorator de Validação: status desconhecido e quantidade zero são rejeitados")
    void validacaoBarraStatusEQuantidadeInvalidos() {
        ReservaRepositorio repositorio = new ValidacaoReservaRepositorio(base);

        Reserva statusInvalido = Reservas.valida();
        statusInvalido.setStatus("EXTRAVIADA");
        assertThrows(IllegalArgumentException.class, () -> repositorio.cadastrar(statusInvalido));

        Reserva semHospedes = Reservas.valida();
        semHospedes.setQuantidadeHospedes(0);
        assertThrows(IllegalArgumentException.class, () -> repositorio.cadastrar(semHospedes));

        assertEquals(0, base.chamadas());
    }

    @Test
    @DisplayName("Decorator de Validação: atualizar e deletar exigem identificador positivo")
    void validacaoExigeIdentificador() {
        ReservaRepositorio repositorio = new ValidacaoReservaRepositorio(base);

        assertThrows(IllegalArgumentException.class, () -> repositorio.atualizar(Reservas.valida()));
        assertThrows(IllegalArgumentException.class, () -> repositorio.deletar(0));
        assertEquals(0, base.chamadas());
    }

    // ---------------------------------------------------------------- Auditoria

    @Test
    @DisplayName("Decorator de Auditoria: registra cadastro, atualização e exclusão (mais recente primeiro)")
    void auditoriaRegistraEscritas() throws Exception {
        ReservaRepositorio repositorio = new AuditoriaReservaRepositorio(base, auditoria);
        Reserva reserva = Reservas.valida();

        int id = repositorio.cadastrar(reserva);
        reserva.setStatus("CHECKIN_ATIVO");
        repositorio.atualizar(reserva);
        repositorio.deletar(id);

        List<EventoAuditoria> eventos = auditoria.recentes();
        assertEquals(3, eventos.size());
        assertEquals(OperacaoAuditada.EXCLUSAO, eventos.get(0).operacao());
        assertEquals(OperacaoAuditada.ATUALIZACAO, eventos.get(1).operacao());
        assertEquals("CHECKIN_ATIVO", eventos.get(1).status());
        assertEquals(OperacaoAuditada.CADASTRO, eventos.get(2).operacao());
        assertEquals(reserva.getCodigoLocalizador(), eventos.get(2).codigoLocalizador());
        assertEquals(id, eventos.get(2).reservaId());
    }

    @Test
    @DisplayName("Decorator de Auditoria: consultas não geram eventos")
    void auditoriaIgnoraConsultas() throws Exception {
        ReservaRepositorio repositorio = new AuditoriaReservaRepositorio(base, auditoria);

        repositorio.consultarTodos();
        repositorio.consultarById(1);

        assertEquals(0, auditoria.quantidade());
    }

    @Test
    @DisplayName("Decorators combinados: operação barrada pela Validação não aparece na Auditoria")
    void auditoriaNaoRegistraFalhas() {
        ReservaRepositorio repositorio = new AuditoriaReservaRepositorio(new ValidacaoReservaRepositorio(base), auditoria);
        Reserva invalida = Reservas.valida();
        invalida.setValorDiaria(0);

        assertThrows(IllegalArgumentException.class, () -> repositorio.cadastrar(invalida));
        assertEquals(0, auditoria.quantidade());
    }

    @Test
    @DisplayName("RegistroAuditoria descarta os eventos mais antigos ao atingir a capacidade")
    void registroRespeitaCapacidade() {
        RegistroAuditoria pequeno = new RegistroAuditoria(2);
        pequeno.registrar(new EventoAuditoria("t1", OperacaoAuditada.CADASTRO, 1, "A", "CONFIRMADA"));
        pequeno.registrar(new EventoAuditoria("t2", OperacaoAuditada.CADASTRO, 2, "B", "CONFIRMADA"));
        pequeno.registrar(new EventoAuditoria("t3", OperacaoAuditada.CADASTRO, 3, "C", "CONFIRMADA"));

        assertEquals(2, pequeno.quantidade());
        assertEquals(3, pequeno.recentes().get(0).reservaId());
        assertEquals(2, pequeno.recentes().get(1).reservaId());
    }

    // ---------------------------------------------------------------- Log

    @Test
    @DisplayName("Decorator de Log: escreve uma linha por operação com o tempo gasto")
    void logRegistraOperacoes() throws Exception {
        ReservaRepositorio repositorio = new LogReservaRepositorio(base, linhasDeLog::add);

        int id = repositorio.cadastrar(Reservas.valida());
        repositorio.consultarById(id);

        assertEquals(2, linhasDeLog.size());
        assertTrue(linhasDeLog.get(0).contains("cadastrar OK"));
        assertTrue(linhasDeLog.get(1).contains("consultarById(id=" + id + ") OK"));
    }

    @Test
    @DisplayName("Decorator de Log: registra a falha e relança a MESMA exceção (contrato preservado)")
    void logRelancaFalhas() {
        ReservaRepositorio repositorio = new LogReservaRepositorio(new ValidacaoReservaRepositorio(base), linhasDeLog::add);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class, () -> repositorio.deletar(-1));

        assertNotNull(erro.getMessage());
        assertEquals(1, linhasDeLog.size());
        assertTrue(linhasDeLog.get(0).contains("FALHOU"));
    }

    // ---------------------------------------------------------------- Liskov / composição

    @Test
    @DisplayName("Liskov: a pilha completa de decorators substitui o repositório original sem mudar o resultado")
    void pilhaCompletaSubstituiORepositorioOriginal() throws Exception {
        ReservaRepositorio pilha = Dependencias.decorarRepositorioDeReservas(base, auditoria);
        assertInstanceOf(LogReservaRepositorio.class, pilha);

        Reserva reserva = Reservas.valida();
        int id = pilha.cadastrar(reserva);

        assertSame(reserva, pilha.consultarById(id));
        assertEquals(base.consultarTodos().size(), pilha.consultarTodos().size());
        assertEquals(base.contarReservasSobrepostas(4, reserva.getDataCheckIn(), reserva.getDataCheckOut(), 0),
                pilha.contarReservasSobrepostas(4, reserva.getDataCheckIn(), reserva.getDataCheckOut(), 0));
        assertEquals(1, auditoria.quantidade());
    }

    @Test
    @DisplayName("Decorator não aceita componente nulo")
    void decoratorExigeComponente() {
        assertThrows(NullPointerException.class, () -> new ValidacaoReservaRepositorio(null));
        assertThrows(IllegalArgumentException.class, () -> new AuditoriaReservaRepositorio(base, null));
    }
}
