package service;

import dao.AcomodacaoDAO;
import java.time.LocalDate;
import java.util.List;
import model.Hospede;
import model.Reserva;
import model.strategy.CalculadoraPreco;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import suporte.HospedeRepositorioEmMemoria;
import suporte.ReservaRepositorioEmMemoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes unitários do ReservaService com dependências falsas injetadas pelo construtor (DIP):
 * nenhum acesso a banco de dados.
 */
class ReservaServiceUnitarioTest {

    private ReservaRepositorioEmMemoria reservas;
    private ReservaService service;
    private Hospede titular;

    @BeforeEach
    void preparar() {
        reservas = new ReservaRepositorioEmMemoria();
        HospedeRepositorioEmMemoria hospedes = new HospedeRepositorioEmMemoria();
        titular = hospedes.adicionar("Ana Titular", "ana@teste.com", "123456", "CLIENTE");
        service = new ReservaService(reservas, hospedes, new AcomodacaoDAO(), new CalculadoraPreco());
    }

    private static PedidoReserva pedido(int acomodacaoId, int diasAteEntrada, int noites, List<String> servicos, String pagamento) {
        LocalDate entrada = LocalDate.now().plusDays(diasAteEntrada);
        return new PedidoReserva(acomodacaoId, entrada.toString(), entrada.plusDays(noites).toString(),
                2, pagamento, "Teste", servicos, null);
    }

    @Test
    @DisplayName("criar: monta a reserva com Factory Method (serviços) e Strategy (total) e grava como CONFIRMADA")
    void criarReservaCompleta() throws Exception {
        Reserva criada = service.criar(pedido(4, 5, 3, List.of("cafe", "spa", "CAFE"), "CARTAO_CREDITO"), titular);

        assertTrue(criada.getId() > 0);
        assertEquals("CONFIRMADA", criada.getStatus());
        assertEquals(4, criada.getAcomodacaoId());
        assertEquals(2, criada.getServicos().size(), "Códigos repetidos devem ser ignorados");
        assertEquals(3, criada.getServicos().get(0).getQuantidade(), "Café da manhã é cobrado por noite");
        assertTrue(criada.getValorTotal() > 3 * 250.0, "Total deve incluir diárias, serviços e taxa");
        assertEquals(1, reservas.quantidade());
    }

    @Test
    @DisplayName("criar: rejeita acomodação inexistente, pagamento inválido e serviço desconhecido")
    void criarRejeitaDadosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> service.criar(pedido(99, 5, 2, null, "PIX"), titular));
        assertThrows(IllegalArgumentException.class, () -> service.criar(pedido(4, 5, 2, null, "BITCOIN"), titular));
        assertThrows(IllegalArgumentException.class, () -> service.criar(pedido(4, 5, 2, List.of("helicoptero"), "PIX"), titular));
        assertThrows(IllegalArgumentException.class, () -> service.criar(pedido(4, -3, 2, null, "PIX"), titular));
        assertEquals(0, reservas.quantidade());
    }

    @Test
    @DisplayName("criar: sem vagas no período lança IllegalStateException (HTTP 409 na API)")
    void criarSemVagas() throws Exception {
        // A Suíte Master (id 2) possui apenas 1 vaga
        service.criar(pedido(2, 20, 3, null, "PIX"), titular);

        assertThrows(IllegalStateException.class, () -> service.criar(pedido(2, 21, 2, null, "PIX"), titular));
        assertEquals(1, reservas.quantidade());
    }

    @Test
    @DisplayName("substituir: preserva código e titular, troca acomodação/status e recalcula o total")
    void substituirReserva() throws Exception {
        Reserva original = service.criar(pedido(4, 5, 2, null, "PIX"), titular);
        LocalDate entrada = LocalDate.now().plusDays(30);

        Reserva alterada = service.substituir(original.getId(), new AlteracaoReserva(
                1, entrada.toString(), entrada.plusDays(4).toString(), 2, "DINHEIRO", "Alterada", "PENDENTE"));

        assertEquals(original.getCodigoLocalizador(), alterada.getCodigoLocalizador());
        assertEquals(titular.getId(), alterada.getHospede().getId());
        assertEquals(1, alterada.getAcomodacaoId());
        assertEquals("PENDENTE", alterada.getStatus());
        assertTrue(alterada.getValorTotal() > original.getValorTotal());
    }

    @Test
    @DisplayName("substituir/remover/buscar: reserva inexistente lança RecursoNaoEncontradoException (HTTP 404)")
    void recursoInexistente() {
        AlteracaoReserva qualquer = new AlteracaoReserva(1, "2030-01-01", "2030-01-02", 1, "PIX", null, "PENDENTE");

        assertThrows(RecursoNaoEncontradoException.class, () -> service.substituir(42, qualquer));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.remover(42));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarObrigatoria(42));
    }

    @Test
    @DisplayName("Liskov: RecursoNaoEncontradoException continua sendo uma IllegalArgumentException")
    void excecaoDeNaoEncontradoESubstituivel() {
        IllegalArgumentException comoLegado = assertThrows(IllegalArgumentException.class, () -> service.buscarObrigatoria(7));
        assertTrue(comoLegado instanceof RecursoNaoEncontradoException);
    }
}
