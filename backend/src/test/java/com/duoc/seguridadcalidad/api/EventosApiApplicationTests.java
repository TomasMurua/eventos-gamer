package com.duoc.seguridadcalidad.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.duoc.seguridadcalidad.api.controller.AuthController;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;

/** Prueba global: el contexto completo de la aplicacion arranca con la base de datos de pruebas. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ScriptsBaseDeDatos.class)
class EventosApiApplicationTests {

    @Autowired
    ApplicationContext contexto;

    @Test
    void contextLoads() {
        assertThat(contexto.getBean(AuthController.class)).isNotNull();
        // Sin el usuario en memoria que Spring Boot crea por defecto
        assertThat(contexto.getBeanNamesForType(UserDetailsService.class)).isEmpty();
    }

    @Test
    void mainArrancaSpringConEstaClaseYLosArgumentos() {
        String[] args = {"--server.port=0"};
        // SpringApplication.run queda simulado: la prueba revisa que main lo llame, sin levantar otro servidor
        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            EventosApiApplication.main(args);
            spring.verify(() -> SpringApplication.run(EventosApiApplication.class, args));
        }
    }
}
