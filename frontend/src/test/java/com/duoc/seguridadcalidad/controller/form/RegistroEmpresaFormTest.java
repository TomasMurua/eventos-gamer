package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RegistroEmpresaFormTest {

    static RegistroEmpresaForm empresa(String nombre, String clave, String confirmacion) {
        RegistroEmpresaForm form = new RegistroEmpresaForm();
        form.setNombre(nombre);
        form.setUsername("pixelco");
        form.setEmail("ventas@pixel.cl");
        form.setPassword(clave);
        form.setConfirmacion(confirmacion);
        return form;
    }

    @Test
    void aceptaRazonSocialConNumerosYSignos() {
        RegistroEmpresaForm form = empresa("Pixel & Co. 2026", "Marcas2026xy", "Marcas2026xy");
        assertThat(camposInvalidos(form)).isEmpty();
        assertThat(form.clavesDistintas()).isFalse();
        assertThat(form.paraApi()).containsEntry("nombre", "Pixel & Co. 2026").doesNotContainKey("rol")
                .doesNotContainKey("confirmacion");
    }

    @Test
    void rechazaHtmlYDetectaClavesDistintas() {
        RegistroEmpresaForm form = empresa("<b>Pixel</b>", "Marcas2026xy", "Otra2026xyz");
        assertThat(camposInvalidos(form)).containsExactly("nombre");
        assertThat(form.clavesDistintas()).isTrue();
        form.olvidarClaves();
        assertThat(form.getPassword()).isNull();
        assertThat(form.getConfirmacion()).isNull();
        assertThat(form.clavesDistintas()).isFalse();
    }
}
