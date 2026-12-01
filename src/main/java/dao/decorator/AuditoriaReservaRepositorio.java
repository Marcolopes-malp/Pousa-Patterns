package dao.decorator;

import dao.ReservaRepositorio;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import model.Reserva;

/**
 * DECORATOR concreto: trilha de auditoria das operações de escrita.
 *
 * Após cada cadastro, atualização ou exclusão bem-sucedidos, registra um {@link EventoAuditoria}
 * no {@link RegistroAuditoria}. Se a operação decorada falhar, nada é registrado.
 * A trilha pode ser consultada pela recepção em {@code GET /api/auditoria}.
 */
public class AuditoriaReservaRepositorio extends ReservaRepositorioDecorator {

    private final RegistroAuditoria registro;

    public AuditoriaReservaRepositorio(ReservaRepositorio decorado, RegistroAuditoria registro) {
        super(decorado);
        if (registro == null) {
            throw new IllegalArgumentException("O registro de auditoria é obrigatório.");
        }
        this.registro = registro;
    }

    @Override
    public int cadastrar(Reserva reserva) throws ClassNotFoundException, SQLException {
        int id = super.cadastrar(reserva);
        registrar(OperacaoAuditada.CADASTRO, id, reserva);
        return id;
    }

    @Override
    public void atualizar(Reserva reserva) throws ClassNotFoundException, SQLException {
        super.atualizar(reserva);
        registrar(OperacaoAuditada.ATUALIZACAO, reserva.getId(), reserva);
    }

    @Override
    public void deletar(int id) throws ClassNotFoundException, SQLException {
        Reserva removida = super.consultarById(id);
        super.deletar(id);
        registrar(OperacaoAuditada.EXCLUSAO, id, removida);
    }

    private void registrar(OperacaoAuditada operacao, int id, Reserva reserva) {
        String agora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        String localizador = reserva == null ? null : reserva.getCodigoLocalizador();
        String status = (reserva == null || operacao == OperacaoAuditada.EXCLUSAO) ? null : reserva.getStatus();
        registro.registrar(new EventoAuditoria(agora, operacao, id, localizador, status));
    }
}
