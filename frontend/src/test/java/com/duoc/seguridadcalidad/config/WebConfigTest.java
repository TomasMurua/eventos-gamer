package com.duoc.seguridadcalidad.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.LocaleResolver;

class WebConfigTest {

    private final LocaleResolver resolver = new WebConfig().localeResolver();

    @Test
    void elSitioSeMuestraEnEspanolDeChileAunqueElNavegadorPidaOtroIdioma() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", "en-US,en;q=0.9");
        request.addPreferredLocale(Locale.US);

        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.forLanguageTag("es-CL"));
    }

    @Test
    void elIdiomaNoSePuedeCambiarDesdeUnaPeticion() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertThatThrownBy(() -> resolver.setLocale(request, new MockHttpServletResponse(), Locale.ENGLISH))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(resolver.resolveLocale(request).getLanguage()).isEqualTo("es");
    }
}
