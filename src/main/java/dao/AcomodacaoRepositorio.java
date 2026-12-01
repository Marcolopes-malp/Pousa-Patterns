package dao;

import java.util.List;
import model.Acomodacao;

/**
 * Abstração do catálogo de Acomodações (SOLID - DIP).
 * Implementada por {@link AcomodacaoDAO} (catálogo em memória).
 */
public interface AcomodacaoRepositorio {

    List<Acomodacao> listarTodas();

    Acomodacao buscarPorId(int id);

    Acomodacao buscarPorNome(String nome);
}
