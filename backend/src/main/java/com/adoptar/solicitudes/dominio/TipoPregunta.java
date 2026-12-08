package com.adoptar.solicitudes.dominio;

/**
 * Tipo de respuesta esperada para una pregunta del cuestionario de un refugio.
 * Debe coincidir con el CHECK {@code ck_preguntas_tipo} de V1.
 */
public enum TipoPregunta {

    TEXTO {
        @Override
        public boolean esValorValido(String valor) {
            return valor != null && !valor.isBlank();
        }
    },
    SI_NO {
        @Override
        public boolean esValorValido(String valor) {
            if (valor == null) {
                return false;
            }
            String normalizado = valor.trim();
            return normalizado.equalsIgnoreCase("SI") || normalizado.equalsIgnoreCase("NO");
        }
    },
    NUMERO {
        @Override
        public boolean esValorValido(String valor) {
            if (valor == null || valor.isBlank()) {
                return false;
            }
            try {
                return Double.isFinite(Double.parseDouble(valor.trim()));
            } catch (NumberFormatException e) {
                return false;
            }
        }
    };

    /** Indica si {@code valor} cumple con el formato esperado para este tipo de pregunta. */
    public abstract boolean esValorValido(String valor);
}
