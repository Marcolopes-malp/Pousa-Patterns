package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Objeto de valor que encapsula o período de uma estadia (Calistenia de Objetos:
 * "envolva tipos primitivos"). Um Período sempre é válido: a saída é posterior à entrada.
 */
public record Periodo(LocalDate entrada, LocalDate saida) {

    public Periodo {
        if (entrada == null || saida == null) {
            throw new IllegalArgumentException("As datas de check-in e check-out são obrigatórias.");
        }
        if (!saida.isAfter(entrada)) {
            throw new IllegalArgumentException("A data de check-out deve ser posterior à data de check-in.");
        }
    }

    public static Periodo de(String entrada, String saida) {
        return new Periodo(converter(entrada, "check-in"), converter(saida, "check-out"));
    }

    public long noites() {
        return ChronoUnit.DAYS.between(entrada, saida);
    }

    private static LocalDate converter(String data, String rotulo) {
        if (data == null || data.trim().isEmpty()) {
            throw new IllegalArgumentException("A data de " + rotulo + " é obrigatória.");
        }
        try {
            return LocalDate.parse(data.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("A data de " + rotulo + " deve estar no formato AAAA-MM-DD.");
        }
    }
}
