package com.duoc.seguridadcalidad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.duoc.seguridadcalidad.backend.BackendClient;
import com.duoc.seguridadcalidad.controller.HomeController;
import com.duoc.seguridadcalidad.security.CustomAuthenticationProvider;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.servlet.LocaleResolver;

/** Prueba global: el contexto completo del frontend arranca con su configuracion de seguridad. */
@SpringBootTest
@AutoConfigureMockMvc
class EventosGamerApplicationTests {

    @Autowired
    ApplicationContext contexto;

    @MockitoBean
    BackendClient backend;

    @Test
    void contextLoads() {
        assertThat(contexto.getBean(HomeController.class)).isNotNull();
        assertThat(contexto.getBeansOfType(SecurityFilterChain.class)).hasSize(1);
        assertThat(contexto.getBean(CustomAuthenticationProvider.class)).isNotNull();
        // El login pasa siempre por la API: sin el usuario en memoria que Spring Boot crea por defecto
        assertThat(contexto.getBeanNamesForType(UserDetailsService.class)).isEmpty();
        assertThat(contexto.getBean(LocaleResolver.class).resolveLocale(new MockHttpServletRequest()))
                .isEqualTo(Locale.forLanguageTag("es-CL"));
    }

    @Test
    void mainArrancaSpringConEstaClaseYLosArgumentos() {
        String[] args = {"--server.port=0"};
        // SpringApplication.run queda simulado: la prueba revisa que main lo llame, sin levantar otro servidor
        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            EventosGamerApplication.main(args);
            spring.verify(() -> SpringApplication.run(EventosGamerApplication.class, args));
        }
    }
}
