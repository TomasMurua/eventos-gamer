package com.duoc.seguridadcalidad.controller.form;

/** Formato de los nombres visibles de las cuentas (el mismo que valida la API). */
final class Nombres {

    /** Personas y empresas (S.A., numeros, "&"). No admite los signos que usa el HTML. */
    static final String CUENTA = "^[\\p{L}\\p{N} .,&'-]*$";

    static final String MENSAJE_CUENTA = "Usa letras, números, espacios y . , & ' -";

    private Nombres() {
    }
}
