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
        assertThat(filtro.revisar("fono 98765-4321")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("tel:+56987654321")).contains(FiltroComentarios.MOTIVO_DATOS);
        // Pegado a una palabra con dos puntos, guion o punto
        assertThat(filtro.revisar("wsp:912345678")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("fono-912345678")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("nro.912345678")).contains(FiltroComentarios.MOTIVO_DATOS);
        assertThat(filtro.revisar("llama al 9 8765 4321 2 veces")).contains(FiltroComentarios.MOTIVO_DATOS);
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
        // Cada letra cirilica y griega que imita una latina
        assertThat(FiltroComentarios.normalizar("аеіоѕсруххкјԁ αειοτρχκν"))
                .isEqualTo("aeioscpyxxkjd aeiotpxkv");
    }

    @Test
    void detectaInsultosConLetrasSeparadasOPalabrasPartidas() {
        assertThat(filtro.revisar("eres un i d i o t a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un i.d.i.o.t.a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un idi.ota")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un idi-ota")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un idi\uD83D\uDE00ota")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un idi\u200Bota")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un ＩＤＩＯＴＡ")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("eres un іdіоtа")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("h i j o d e p u t a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        // Letras sueltas pegadas a una palabra de una letra ("y")
        assertThat(filtro.revisar("eres i d i o t a y feo")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
        assertThat(filtro.revisar("tu y i d i o t a")).contains(FiltroComentarios.MOTIVO_OFENSIVO);
    }

    @Test
    void noPegaPalabrasVecinasSeparadasPorUnEspacio() {
        assertThat(filtro.revisar("Voy con Mari con mis amigos")).isEmpty();
        assertThat(filtro.revisar("fui con la Mari, con ganas de jugar")).isEmpty();
        assertThat(filtro.revisar("el pasto es tupido")).isEmpty();
    }

    @Test
    void fechasMontosYListasDeDiasNoSonTelefonos() {
        assertThat(filtro.revisar("el torneo es el 9-12-2026 20:00 hrs")).isEmpty();
        assertThat(filtro.revisar("9.12.2026 18:00")).isEmpty();
        assertThat(filtro.revisar("dias 9-10-11-12-13 de diciembre")).isEmpty();
        assertThat(filtro.revisar("premio de $900.000.000")).isEmpty();
        assertThat(filtro.revisar("premio de $900000000")).isEmpty();
        // Caso ambiguo conocido: con espacios se escribe igual que 9 12 34 56 78, asi que queda en revision
        assertThat(filtro.revisar("dias 9 10 11 12 13")).contains(FiltroComentarios.MOTIVO_DATOS);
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
        assertThat(FiltroComentarios.patron(List.of(" ", "--"), true)).isNull();
        assertThat(FiltroComentarios.patron(List.of("perra"), true).pattern()).contains("r{2,}").startsWith("(?<!");
        assertThat(FiltroComentarios.patron(List.of("perra"), false).pattern()).doesNotContain("(?<!");
        assertThat(FiltroComentarios.versiones("a b c hola mundo")).containsExactly("a b c hola mundo", "abc hola mundo");
        assertThat(FiltroComentarios.versiones("Idi.ota")).containsExactly("idi ota", "idiota");
        assertThat(FiltroComentarios.versiones("hola")).containsExactly("hola");
        assertThat(FiltroComentarios.letrasSueltas("eres i d i o t a y feo")).containsExactly("idiotay");
        assertThat(FiltroComentarios.letrasSueltas("hola mundo")).isEmpty();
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
