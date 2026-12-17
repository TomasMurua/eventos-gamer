package com.duoc.seguridadcalidad.api.dto;

/** Formato de los nombres visibles de las cuentas. */
public final class Nombres {

    /**
     * Nombre visible de cualquier cuenta, incluidas las empresas (S.A., numeros, "&"). Sirve al editar el perfil o
     * desde el panel de administracion. No admite los signos que usa el HTML (&lt; &gt; " /).
     */
    public static final String CUENTA = "^[\\p{L}\\p{N} .,&'-]+$";

    public static final String MENSAJE_CUENTA = "solo puede tener letras, números, espacios y . , & ' -";

    private Nombres() {
    }
}
