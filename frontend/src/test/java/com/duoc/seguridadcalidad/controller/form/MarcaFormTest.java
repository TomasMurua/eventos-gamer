package com.duoc.seguridadcalidad.controller.form;

import static com.duoc.seguridadcalidad.controller.form.Validacion.camposInvalidos;
import static org.assertj.core.api.Assertions.assertThat;

import com.duoc.seguridadcalidad.backend.Dtos.Marca;
import com.duoc.seguridadcalidad.backend.Dtos.MarcaEvento;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class MarcaFormTest {

    @Test
    void nuevaMarcaActivaEnElInicio() {
        MarcaForm form = new MarcaForm();
        assertThat(form.isActivo()).isTrue();
        assertThat(form.isEnInicio()).isTrue();
        assertThat(form.isEnBusqueda()).isFalse();
        assertThat(form.isEnEventos()).isFalse();
        assertThat(form.getEventos()).isEmpty();
        assertThat(form.sinUbicacion()).isFalse();
    }

    @Test
    void seLlenaConLaMarcaYSeEnviaALaApi() {
        Marca m = new Marca(3L, "NeonByte", "Mensaje", "Rubro", false, false, true, true,
                List.of(new MarcaEvento(6L, "Feria", null)));
        MarcaForm form = MarcaForm.de(m);
        assertThat(form.getMarca()).isEqualTo("NeonByte");
        assertThat(form.getMensaje()).isEqualTo("Mensaje");
        assertThat(form.getRubro()).isEqualTo("Rubro");
        assertThat(form.paraApi()).containsEntry("activo", false).containsEntry("enBusqueda", true)
                .containsEntry("eventos", List.of(6L)).doesNotContainKey("empresa");
        form.setEventos(null);
        assertThat(form.paraApi()).containsEntry("eventos", List.of());
    }

    @Test
    void unaMarcaActivaNecesitaUnaSeccionOUnEvento() {
        MarcaForm form = new MarcaForm();
        form.setEnInicio(false);
        assertThat(form.sinUbicacion()).isTrue();
        form.setEventos(null);
        assertThat(form.sinUbicacion()).isTrue();
        form.setEventos(List.of(6L));
        assertThat(form.sinUbicacion()).isFalse();
        form.setEventos(List.of());
        form.setEnBusqueda(true);
        assertThat(form.sinUbicacion()).isFalse();
        form.setEnBusqueda(false);
        form.setEnEventos(true);
        assertThat(form.sinUbicacion()).isFalse();
        form.setEnEventos(false);
        form.setActivo(false);
        assertThat(form.sinUbicacion()).isFalse();
    }

    @Test
    void validaTextosYCantidadDeEventos() {
        MarcaForm form = new MarcaForm();
        form.setMarca("");
        form.setMensaje("x".repeat(161));
        form.setRubro("");
        form.setEventos(new ArrayList<>(LongStream.rangeClosed(1, 21).boxed().toList()));
        assertThat(camposInvalidos(form)).containsExactlyInAnyOrder("marca", "mensaje", "rubro", "eventos");
    }
}
