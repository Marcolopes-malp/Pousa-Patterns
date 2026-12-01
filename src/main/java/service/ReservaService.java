package service;

import dao.AcomodacaoRepositorio;
import dao.HospedeRepositorio;
import dao.ReservaRepositorio;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import model.Acomodacao;
import model.FormaPagamento;
import model.Hospede;
import model.ItemServico;
import model.Periodo;
import model.Reserva;
import model.ReservaBuilder;
import model.StatusReserva;
import model.factory.ServicoFactory;
import model.strategy.CalculadoraPreco;
import model.strategy.ResultadoCalculoPreco;
import util.Seguranca;

/**
 * Camada de Serviço (Service Layer) para gerenciamento de Reservas.
 * Centraliza e encapsula as regras de negócio de cadastro, check-in e atualização (Tarefa A3).
 *
 * SOLID - DIP: depende apenas das abstrações {@link ReservaRepositorio}, {@link HospedeRepositorio}
 * e {@link AcomodacaoRepositorio}, recebidas pelo construtor (injeção de dependência).
 * Quem decide a implementação concreta (DAO JDBC + Decorators) é {@code config.Dependencias}.
 */
public class ReservaService {

    private static final String[] FORMAS_PAGAMENTO_ACEITAS = {"PIX", "CARTAO_CREDITO", "TRANSFERENCIA", "DINHEIRO"};

    private final ReservaRepositorio reservaDAO;
    private final HospedeRepositorio hospedeDAO;
    private final AcomodacaoRepositorio acomodacoes;
    private final CalculadoraPreco calculadoraPreco;

    public ReservaService(ReservaRepositorio reservas, HospedeRepositorio hospedes,
                          AcomodacaoRepositorio acomodacoes, CalculadoraPreco calculadoraPreco) {
        this.reservaDAO = Objects.requireNonNull(reservas, "Repositório de reservas é obrigatório.");
        this.hospedeDAO = Objects.requireNonNull(hospedes, "Repositório de hóspedes é obrigatório.");
        this.acomodacoes = Objects.requireNonNull(acomodacoes, "Repositório de acomodações é obrigatório.");
        this.calculadoraPreco = Objects.requireNonNull(calculadoraPreco, "Calculadora de preço é obrigatória.");
    }

    /**
     * Cadastra uma nova reserva validando disponibilidade de vagas no período.
     */
    public Reserva cadastrar(Reserva reserva) throws SQLException, ClassNotFoundException {
        if (reserva == null) {
            throw new IllegalArgumentException("Dados da reserva não fornecidos.");
        }

        if (reserva.getAcomodacaoId() > 0 && reserva.getAcomodacao() != null) {
            int sobrepostas = reservaDAO.contarReservasSobrepostas(
                    reserva.getAcomodacaoId(),
                    reserva.getDataCheckIn(),
                    reserva.getDataCheckOut(),
                    0
            );
            if (sobrepostas >= reserva.getAcomodacao().getVagasRestantes()) {
                throw new IllegalStateException("A acomodação '" + reserva.getAcomodacao().getNome() +
                        "' não possui vagas suficientes para o período de " +
                        reserva.getDataCheckIn() + " a " + reserva.getDataCheckOut() + ".");
            }
        }

        int id = reservaDAO.cadastrar(reserva);
        reserva.setId(id);
        return reserva;
    }

    /**
     * Executa a regra de negócio do Check-In com validação de status e geração de PIN.
     */
    public ResultadoCheckIn checkIn(int reservaId, Hospede usuarioLogado) throws SQLException, ClassNotFoundException {
        if (usuarioLogado == null) {
            throw new SecurityException("Usuário deve estar autenticado para realizar check-in.");
        }

        Reserva reserva = reservaDAO.consultarById(reservaId);
        if (reserva == null) {
            throw new RecursoNaoEncontradoException("Reserva #" + reservaId + " não encontrada para processar check-in.");
        }

        // Controle de Acesso: apenas recepção ou o próprio titular
        if (!usuarioLogado.isRecepcao() && (reserva.getHospede() == null || reserva.getHospede().getId() != usuarioLogado.getId())) {
            throw new SecurityException("Acesso não autorizado: você só pode realizar o check-in de suas próprias reservas.");
        }

        StatusReserva statusAtual = StatusReserva.fromString(reserva.getStatus());

        // Se o check-in já estiver ativo, retorna aviso sem alterar PIN
        if (statusAtual == StatusReserva.CHECKIN_ATIVO) {
            return new ResultadoCheckIn(true, reserva, null, 0);
        }

        if (statusAtual == StatusReserva.CANCELADA) {
            throw new IllegalStateException("Não é possível realizar check-in: a reserva #" + reservaId + " está cancelada.");
        }

        if (statusAtual == StatusReserva.FINALIZADA) {
            throw new IllegalStateException("Não é possível realizar check-in: a reserva #" + reservaId + " já foi finalizada.");
        }

        if (!statusAtual.podeFazerCheckIn()) {
            throw new IllegalStateException("Check-in não permitido para reservas com status '" + statusAtual.getDescricao() + "'.");
        }

        // Validação temporal
        LocalDate hoje = LocalDate.now();
        LocalDate in = LocalDate.parse(reserva.getDataCheckIn());
        LocalDate out = LocalDate.parse(reserva.getDataCheckOut());

        if (!usuarioLogado.isRecepcao() && hoje.isBefore(in.minusDays(1))) {
            throw new IllegalStateException("O check-in antecipado online fica disponível a partir da véspera da data de entrada (" + in.minusDays(1) + ").");
        }

        if (hoje.isAfter(out)) {
            throw new IllegalStateException("Não é possível realizar check-in: o período desta reserva encerrou em " + out + ".");
        }

        long totalDias = ChronoUnit.DAYS.between(in, out);
        if (totalDias <= 0) totalDias = 1;

        ResultadoCalculoPreco calculo = calculadoraPreco.calcular(
                totalDias,
                reserva.getValorDiaria(),
                reserva.getServicos(),
                reserva.getFormaPagamento()
        );

        int pin = Seguranca.gerarPinFechaduraSeguro();
        reserva.setStatus(StatusReserva.CHECKIN_ATIVO.name());

        String obsOriginal = (reserva.getObservacoes() != null) ? reserva.getObservacoes() : "";
        obsOriginal = obsOriginal.replaceAll("\\[Check-In.*?\\]", "").trim();

        String pinTag = "[Check-In realizado. PIN Smart-Lock: " + pin + "]";
        String novaObs = obsOriginal.isEmpty() ? pinTag : obsOriginal + " " + pinTag;
        if (novaObs.length() > 480) {
            novaObs = novaObs.substring(0, 480);
        }
        reserva.setObservacoes(novaObs);

        reservaDAO.atualizar(reserva);

        return new ResultadoCheckIn(false, reserva, calculo, pin);
    }

    /**
     * Atualiza os dados de uma reserva existente e opcionalmente valida e atualiza o hóspede.
     */
    public void atualizar(Reserva reserva, Hospede hospedeAtualizado) throws SQLException, ClassNotFoundException {
        if (reserva == null) {
            throw new IllegalArgumentException("Reserva não fornecida para atualização.");
        }

        if (hospedeAtualizado != null && hospedeAtualizado.getId() > 0) {
            String email = hospedeAtualizado.getEmail();
            if (email != null && !email.trim().isEmpty()) {
                Hospede outro = hospedeDAO.buscarPorEmail(email.trim());
                if (outro != null && outro.getId() != hospedeAtualizado.getId()) {
                    throw new IllegalArgumentException("O e-mail '" + email.trim() + "' já está cadastrado para outro hóspede.");
                }
            }
            hospedeDAO.atualizar(hospedeAtualizado);
        }

        // Validação de disponibilidade de vagas caso o status não seja cancelada
        if (reserva.getAcomodacaoId() > 0 && !"CANCELADA".equalsIgnoreCase(reserva.getStatus()) && reserva.getAcomodacao() != null) {
            int sobrepostas = reservaDAO.contarReservasSobrepostas(
                    reserva.getAcomodacaoId(),
                    reserva.getDataCheckIn(),
                    reserva.getDataCheckOut(),
                    reserva.getId()
            );
            if (sobrepostas >= reserva.getAcomodacao().getVagasRestantes()) {
                throw new IllegalStateException("Desculpe, a acomodação '" + reserva.getAcomodacao().getNome() +
                        "' não possui vagas suficientes para o período informado.");
            }
        }

        reservaDAO.atualizar(reserva);
    }

    public Reserva consultarPorId(int id) throws SQLException, ClassNotFoundException {
        return reservaDAO.consultarById(id);
    }

    public List<Reserva> listarTodas() throws SQLException, ClassNotFoundException {
        return reservaDAO.consultarTodos();
    }

    public List<Reserva> listarPorHospede(int hospedeId) throws SQLException, ClassNotFoundException {
        return reservaDAO.listarPorHospede(hospedeId);
    }

    public void deletar(int id) throws SQLException, ClassNotFoundException {
        reservaDAO.deletar(id);
    }

    // ------------------------------------------------------------------
    // Operações usadas pela API REST
    // ------------------------------------------------------------------

    /**
     * Busca a reserva ou lança {@link RecursoNaoEncontradoException} (HTTP 404 na API).
     */
    public Reserva buscarObrigatoria(int id) throws SQLException, ClassNotFoundException {
        Reserva reserva = reservaDAO.consultarById(id);
        if (reserva == null) {
            throw new RecursoNaoEncontradoException("Reserva #" + id + " não encontrada.");
        }
        return reserva;
    }

    /**
     * Cria uma reserva a partir de um pedido: valida acomodação e período, cria os serviços
     * via FACTORY METHOD, calcula o total via STRATEGY, monta com o BUILDER e grava validando vagas.
     */
    public Reserva criar(PedidoReserva pedido, Hospede titular) throws SQLException, ClassNotFoundException {
        if (pedido == null) {
            throw new IllegalArgumentException("Dados da reserva não informados.");
        }
        if (titular == null || titular.getId() <= 0) {
            throw new IllegalArgumentException("Hóspede titular da reserva não informado.");
        }

        Acomodacao acomodacao = acomodacaoObrigatoria(pedido.acomodacaoId());
        Periodo periodo = Periodo.de(pedido.dataCheckIn(), pedido.dataCheckOut());
        int quantidadeHospedes = quantidadeValida(pedido.quantidadeHospedes());
        FormaPagamento formaPagamento = formaPagamentoValida(pedido.formaPagamento());
        List<ItemServico> servicos = criarServicos(pedido.servicos(), periodo, quantidadeHospedes);

        ResultadoCalculoPreco calculo = calculadoraPreco.calcular(
                periodo.noites(), acomodacao.getValorDiaria(), servicos, formaPagamento.getCodigo());

        Reserva reserva = ReservaBuilder.novo()
                .comHospede(titular)
                .comAcomodacao(acomodacao)
                .comPeriodo(periodo.entrada(), periodo.saida())
                .comQuantidadeHospedes(quantidadeHospedes)
                .comValorTotal(calculo.getValorTotalFinal())
                .comFormaPagamento(formaPagamento)
                .comObservacoes(pedido.observacoes())
                .comStatus(StatusReserva.CONFIRMADA)
                .comServicos(servicos)
                .constroi();

        return cadastrar(reserva);
    }

    /**
     * Substitui os dados editáveis de uma reserva existente (semântica do PUT).
     * Diária e total são recalculados; código, titular, serviços e data de criação são preservados.
     */
    public Reserva substituir(int id, AlteracaoReserva alteracao) throws SQLException, ClassNotFoundException {
        if (alteracao == null) {
            throw new IllegalArgumentException("Dados da reserva não informados.");
        }
        Reserva atual = buscarObrigatoria(id);

        Acomodacao acomodacao = acomodacaoObrigatoria(alteracao.acomodacaoId());
        Periodo periodo = Periodo.de(alteracao.dataCheckIn(), alteracao.dataCheckOut());
        int quantidadeHospedes = quantidadeValida(alteracao.quantidadeHospedes());
        FormaPagamento formaPagamento = formaPagamentoValida(alteracao.formaPagamento());
        StatusReserva status = statusValido(alteracao.status());

        ResultadoCalculoPreco calculo = calculadoraPreco.calcular(
                periodo.noites(), acomodacao.getValorDiaria(), atual.getServicos(), formaPagamento.getCodigo());

        Reserva alterada = ReservaBuilder.novo()
                .comId(atual.getId())
                .comCodigoLocalizador(atual.getCodigoLocalizador())
                .comHospede(atual.getHospede())
                .comAcomodacao(acomodacao)
                .comPeriodo(periodo.entrada(), periodo.saida())
                .comQuantidadeHospedes(quantidadeHospedes)
                .comValorTotal(calculo.getValorTotalFinal())
                .comFormaPagamento(formaPagamento)
                .comObservacoes(alteracao.observacoes())
                .comStatus(status)
                .comDataCriacao(atual.getDataCriacao())
                .comServicos(atual.getServicos())
                .constroi();

        atualizar(alterada, null);
        return buscarObrigatoria(id);
    }

    /**
     * Remove a reserva (e seus serviços) ou lança {@link RecursoNaoEncontradoException}.
     */
    public void remover(int id) throws SQLException, ClassNotFoundException {
        buscarObrigatoria(id);
        reservaDAO.deletar(id);
    }

    private Acomodacao acomodacaoObrigatoria(Integer acomodacaoId) {
        if (acomodacaoId == null) {
            throw new IllegalArgumentException("O campo 'acomodacaoId' é obrigatório.");
        }
        Acomodacao acomodacao = acomodacoes.buscarPorId(acomodacaoId);
        if (acomodacao == null) {
            throw new IllegalArgumentException("Acomodação #" + acomodacaoId + " não existe no catálogo.");
        }
        return acomodacao;
    }

    private static int quantidadeValida(Integer quantidadeHospedes) {
        if (quantidadeHospedes == null || quantidadeHospedes <= 0) {
            throw new IllegalArgumentException("O campo 'quantidadeHospedes' deve ser maior que zero.");
        }
        return quantidadeHospedes;
    }

    private static FormaPagamento formaPagamentoValida(String formaPagamento) {
        if (formaPagamento == null || formaPagamento.trim().isEmpty()) {
            return FormaPagamento.PIX;
        }
        String codigo = formaPagamento.trim().toUpperCase(Locale.ROOT);
        for (String aceita : FORMAS_PAGAMENTO_ACEITAS) {
            if (aceita.equals(codigo)) {
                return FormaPagamento.fromString(codigo);
            }
        }
        throw new IllegalArgumentException("Forma de pagamento inválida: '" + formaPagamento
                + "'. Use PIX, CARTAO_CREDITO, TRANSFERENCIA ou DINHEIRO.");
    }

    private static StatusReserva statusValido(String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException("O campo 'status' é obrigatório.");
        }
        StatusReserva convertido = StatusReserva.fromString(status);
        if (!convertido.name().equalsIgnoreCase(status.trim())) {
            throw new IllegalArgumentException("Status inválido: '" + status
                    + "'. Use PENDENTE, CONFIRMADA, CHECKIN_ATIVO, FINALIZADA ou CANCELADA.");
        }
        return convertido;
    }

    /**
     * Cria os itens de serviço pelos códigos informados usando o FACTORY METHOD,
     * com as mesmas regras de quantidade da tela de reserva.
     */
    private static List<ItemServico> criarServicos(List<String> codigos, Periodo periodo, int quantidadeHospedes) {
        List<ItemServico> itens = new ArrayList<>();
        if (codigos == null) {
            return itens;
        }
        Set<String> semRepeticao = new LinkedHashSet<>();
        for (String codigo : codigos) {
            if (codigo == null || codigo.trim().isEmpty()) {
                throw new IllegalArgumentException("Código de serviço vazio na lista 'servicos'.");
            }
            semRepeticao.add(codigo.trim().toLowerCase(Locale.ROOT));
        }
        for (String codigo : semRepeticao) {
            itens.add(ServicoFactory.obterFabrica(codigo).criarServico(quantidadePara(codigo, periodo, quantidadeHospedes)));
        }
        return itens;
    }

    private static int quantidadePara(String codigo, Periodo periodo, int quantidadeHospedes) {
        if ("cafe".equals(codigo)) {
            return (int) periodo.noites();
        }
        if ("passeio".equals(codigo) || "barco".equals(codigo)) {
            return quantidadeHospedes;
        }
        return 1;
    }

    /**
     * DTO de resultado do processamento de Check-in.
     */
    public static class ResultadoCheckIn {
        private final boolean jaRealizado;
        private final Reserva reserva;
        private final ResultadoCalculoPreco calculo;
        private final int pin;

        public ResultadoCheckIn(boolean jaRealizado, Reserva reserva, ResultadoCalculoPreco calculo, int pin) {
            this.jaRealizado = jaRealizado;
            this.reserva = reserva;
            this.calculo = calculo;
            this.pin = pin;
        }

        public boolean isJaRealizado() {
            return jaRealizado;
        }

        public Reserva getReserva() {
            return reserva;
        }

        public ResultadoCalculoPreco getCalculo() {
            return calculo;
        }

        public int getPin() {
            return pin;
        }
    }
}
