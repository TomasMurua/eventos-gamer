package com.duoc.seguridadcalidad.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EnlacesCompartirTest {

    @Test
    void elNombreDelEventoNoPuedeAgregarParametros() {
        var enlaces = EnlacesCompartir.para("https://ljcs.cl/eventos/5", "Copa {&url=https://evil.example/x} en LJCS");
        var x = enlaces.stream().filter(e -> e.red().equals("X")).findFirst().orElseThrow();
        assertThat(x.url()).startsWith("https://x.com/intent/post?text=Copa%20%7B%26url%3Dhttps")
                .endsWith("&url=https%3A%2F%2Fljcs.cl%2Feventos%2F5")
                .doesNotContain("&url=https://evil");
        assertThat(enlaces).hasSize(5);
    }

    @Test
    void cadaRedRecibeElTextoYLaUrlCodificadosEnSuFormato() {
        var enlaces = EnlacesCompartir.para("https://ljcs.cl/eventos/5", "Fest en LJCS");

        assertThat(enlaces).extracting(EnlacesCompartir.Enlace::red)
                .containsExactly("WhatsApp", "X", "Facebook", "LinkedIn", "Telegram");
        assertThat(enlaces).extracting(EnlacesCompartir.Enlace::url).containsExactly(
                "https://wa.me/?text=Fest%20en%20LJCS%20https%3A%2F%2Fljcs.cl%2Feventos%2F5",
                "https://x.com/intent/post?text=Fest%20en%20LJCS&url=https%3A%2F%2Fljcs.cl%2Feventos%2F5",
                "https://www.facebook.com/sharer/sharer.php?u=https%3A%2F%2Fljcs.cl%2Feventos%2F5",
                "https://www.linkedin.com/sharing/share-offsite/?url=https%3A%2F%2Fljcs.cl%2Feventos%2F5",
                "https://t.me/share/url?url=https%3A%2F%2Fljcs.cl%2Feventos%2F5&text=Fest%20en%20LJCS");
    }
}
