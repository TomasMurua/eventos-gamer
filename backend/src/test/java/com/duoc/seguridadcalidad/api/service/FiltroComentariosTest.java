package com.duoc.seguridadcalidad.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
import java.util.List;
import org.junit.jupiter.api.Test;

class FiltroComentariosTest {

    /** Usa las listas reales de src/main/resources/moderacion. */
    final FiltroComentarios filtro = new FiltroComentarios();

    @Test
    void publicaLosComentariosNormales() {
        assertThat(filtro.revisar("¡Nos vemos en la final! Llevo 2 controles.")).isEmpty();
        assertThat(filtro.revisar(null)).isEmpty();
        assertThat(filtro.revisar("   ")).isEmpty();
        // Una palabra que contiene un termino no se marca (no es palabra completa)
        assertThat(filtro.revisar("Los idiotismos del idioma")).isEmpty();
    }

    @Test
    void detectaInsultosAunqueEstenDisfrazados() {
        assertThat(filtro.revisar("eres un IDIOTA")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("1d10t4aaa")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("puros imbéciles")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("son unos idiotas")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
    }

    @Test
    void lasAmenazasTienenPrioridadSobreLosInsultos() {
        assertThat(filtro.revisar("idiota, te voy a matar")).contains(FiltroComentarios.MOTIVO_ILEGAL);
        assertThat(filtro.revisar("V3nd0 dr0g4 barata")).contains(FiltroComentarios.MOTIVO_ILEGAL);
    }

    @Test
    void detectaRutYCelularChileno() {
        assertThat(filtro.revisar("mi rut es 12.345.678-9")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("rut 9876543-k")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("llamame al +56 9 1234 5678")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("whatsapp 912345678")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("whatsapp 9 12 34 56 78")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("fono 9.1234.5678")).contains(FiltroComentarios.MOTIVO_DATOS);
        // Un numero largo cualquiera no es un celular
        assertThat(filtro.revisar("premio de 1912345678901 puntos")).isEmpty();
    }

    @Test
    void normalizaTildesNumerosAnchoCompletoEInvisibles() {
        assertThat(FiltroComentarios.normalizar("ÁRBOL  $up3r   g4m3r!!")).isEqualTo("arbol super gamerii");
        assertThat(FiltroComentarios.normalizar("@7@que")).isEqualTo("ataque");
        // Letras de ancho completo, un espacio de ancho cero y letras cirilicas que imitan a las latinas
        assertThat(FiltroComentarios.normalizar("ＩＤＩＯＴＡ")).isEqualTo("idiota");
        assertThat(FiltroComentarios.normalizar("idi\u200Bota")).isEqualTo("idiota");
        assertThat(FiltroComentarios.normalizar("іdіоtа")).isEqualTo("idiota");
    }

    @Test
    void detectaInsultosConLetrasSeparadasOPalabrasPartidas() {
        assertThat(filtro.revisar("eres un i d i o t a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un i.d.i.o.t.a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un idi.ota")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("que es tupido")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un idi\u200Bota")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un ＩＤＩＯＴＡ")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un іdіоtа")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("h i j o d e p u t a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
    }

    @Test
    void unaLetraDobleDelTerminoNoSeConfundeConUnaSimple() {
        // "perra" exige dos r: "pera" es una fruta
        assertThat(filtro.revisar("Traje peras para compartir")).isEmpty();
        assertThat(filtro.revisar("que perraaa")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("que perrrra")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
    }

    @Test
    void armaUnPatronPorListaYLasVersionesDelTexto() {
        assertThat(FiltroComentarios.patron(java.util.List.of(" ", "--"))).isNull();
        assertThat(FiltroComentarios.patron(java.util.List.of("perra")).pattern()).contains("r{2,}");
        assertThat(FiltroComentarios.versiones("a b c hola mundo"))
                .contains("a b c hola mundo", "abc hola mundo", "holamundo");
        assertThat(FiltroComentarios.versiones("hola")).containsExactly("hola");
    }

    @Test
    void listasPropiasIgnoranLineasVacias() {
        FiltroComentarios propio = new FiltroComentarios(List.of("tonto", " ", "--"), List.of());
        assertThat(propio.revisar("que tontos")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(propio.revisar("tontorron")).isEmpty();
    }

    @Test
    void leeLasListasDelClasspath() {
        assertThat(FiltroComentarios.leer("moderacion/ofensivos.txt")).contains("idiota").noneMatch(l -> l.startsWith("#"));
        assertThatThrownBy(() -> FiltroComentarios.leer("moderacion/no-existe.txt"))
                .isInstanceOf(UncheckedIOException.class);
    }
}
