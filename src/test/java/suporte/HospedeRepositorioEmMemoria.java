package suporte;

import dao.HospedeRepositorio;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Hospede;

/**
 * Implementação falsa (em memória) do repositório de hóspedes. Senhas em texto puro: apenas para testes.
 */
public class HospedeRepositorioEmMemoria implements HospedeRepositorio {

    private final Map<Integer, Hospede> hospedes = new LinkedHashMap<>();
    private int proximoId = 1;

    public Hospede adicionar(String nome, String email, String senha, String perfil) {
        Hospede h = new Hospede(0, nome, "000.000.000-00", email, "(11) 90000-0000", "Mogi das Cruzes - SP", senha, perfil);
        cadastrar(h);
        return h;
    }

    @Override
    public int cadastrar(Hospede hospede) {
        int id = proximoId++;
        hospede.setId(id);
        hospedes.put(id, hospede);
        return id;
    }

    @Override
    public Hospede autenticar(String email, String senha) {
        Hospede h = buscarPorEmail(email);
        if (h == null || senha == null || !senha.equals(h.getSenha())) {
            return null;
        }
        return copiar(h);
    }

    @Override
    public Hospede buscarPorEmail(String email) {
        for (Hospede h : hospedes.values()) {
            if (h.getEmail().equalsIgnoreCase(email == null ? "" : email.trim())) {
                return h;
            }
        }
        return null;
    }

    @Override
    public void atualizar(Hospede hospede) {
        hospedes.put(hospede.getId(), hospede);
    }

    @Override
    public void deletar(int id) {
        hospedes.remove(id);
    }

    @Override
    public Hospede consultarById(int id) {
        return hospedes.get(id);
    }

    @Override
    public List<Hospede> consultarTodos() {
        return new ArrayList<>(hospedes.values());
    }

    private static Hospede copiar(Hospede h) {
        return new Hospede(h.getId(), h.getNomeCompleto(), h.getCpf(), h.getEmail(), h.getTelefone(),
                h.getCidadeOrigem(), h.getSenha(), h.getPerfil());
    }
}
