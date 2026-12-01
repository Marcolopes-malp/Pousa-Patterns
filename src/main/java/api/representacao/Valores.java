package api.representacao;

/**
 * Formatação de valores monetários nas representações JSON.
 */
final class Valores {

    private Valores() {
    }

    /** Arredonda para centavos, evitando dízimas de ponto flutuante no JSON (ex.: 1234.5000000001). */
    static double duasCasas(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
