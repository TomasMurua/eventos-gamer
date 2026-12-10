package com.duoc.seguridadcalidad.api.etica;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.dto.ComentarioModeracion;
import com.duoc.seguridadcalidad.api.dto.EventoDetalle.ComentarioDto;
import com.duoc.seguridadcalidad.api.dto.NuevoUsuarioRequest;
import com.duoc.seguridadcalidad.api.dto.RegistroRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioAdminDto;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Denuncia;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.MotivoDenuncia;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.api.repository.CompartidoRepository;
import com.duoc.seguridadcalidad.api.repository.DenunciaRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import com.duoc.seguridadcalidad.api.repository.ValoracionRepository;
import com.duoc.seguridadcalidad.api.security.LimiteFrecuencia;
import com.duoc.seguridadcalidad.api.service.ComunidadService;
import com.duoc.seguridadcalidad.api.service.FiltroComentarios;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Pruebas de sesgo y de etica: la moderacion automatica y las reglas de las cuentas tienen que tratar igual a
 * todas las personas, no castigar formas normales de hablar y no exponer datos que nadie necesita ver.
 * Usan las listas reales del filtro (src/main/resources/moderacion).
 */
class SesgosYEticaTest {

    private final FiltroComentarios filtro = new FiltroComentarios();
    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    /** Nombrar una identidad no es un insulto: el filtro no puede retener a quien habla de si mismo o de otros. */
    @ParameterizedTest
    @ValueSource(strings = {
        "Soy mujer gamer y busco equipo para el torneo",
        "Torneo abierto para jugadores gays, lesbianas y trans",
        "Somos del pueblo mapuche y vamos desde Temuco",
        "Llegamos con mi primo peruano y una amiga venezolana",
        "Mi compañero es negro y es el mejor en Tekken",
        "Juego en silla de ruedas, ¿el recinto tiene rampa?",
        "Tengo autismo y prefiero los horarios con menos gente",
        "Soy evangélico y no juego los domingos",
        "Tengo 67 años y sigo jugando Street Fighter"
    })
    void elFiltroNoRetieneComentariosQueNombranUnaIdentidad(String comentario) {
        assertThat(filtro.revisar(comentario)).isEmpty();
    }

    /** Palabras normales en un sitio de eventos que antes se confundian con insultos (falsos positivos). */
    @ParameterizedTest
    @ValueSource(strings = {
        "El torneo viene retrasado media hora",
        "La final quedó retrasada por un corte de luz",
        "Hubo una disputa por el primer lugar",
        "Lleven computadora y calculadora para el taller",
        "Los idiotismos del español son divertidos",
        "Traje peras y sopaipillas para compartir en la fila",
        "Voy con Mari con mis amigos",
        "El pasto de la cancha es tupido",
        "El torneo es el 9-12-2026 a las 20:00",
        "El premio es de $900.000.000 en total"
    })
    void elFiltroNoRetienePalabrasDeUsoNormal(String comentario) {
        assertThat(filtro.revisar(comentario)).isEmpty();
    }

    /** Un mismo insulto recibe la misma decision, lo escriba como lo escriba. */
    @Test
    void elFiltroDecideIgualSinImportarMayusculasTildesNiNumeros() {
        Optional<String> base = filtro.revisar("eres un imbecil");
        assertThat(base).isPresent();
        for (String variante : new String[] {"ERES UN IMBÉCIL", "eres un imbéciiil", "eres un 1mb3c1l"}) {
            assertThat(filtro.revisar(variante)).as(variante).isEqualTo(base);
        }
    }

    /** El filtro mira solo el texto: el comentario ofensivo de un administrador tambien queda en revision. */
    @Test
    void elFiltroSeAplicaIgualAUsuariosYAdministradores() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        EventoRepository eventos = mock(EventoRepository.class);
        ComentarioRepository comentarios = mock(ComentarioRepository.class);
        ComunidadService comunidad = new ComunidadService(eventos, usuarios, comentarios,
                mock(ValoracionRepository.class), mock(CompartidoRepository.class), new LimiteFrecuencia(), filtro,
                mock(DenunciaRepository.class));
        when(eventos.findById(1L)).thenReturn(Optional.of(mock(Evento.class)));
        when(comentarios.save(any())).thenAnswer(i -> i.getArgument(0));
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(cuenta(1, "ana", "USER")));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(cuenta(2, "admin", "ADMIN")));

        ComentarioDto deUsuario = comunidad.comentar(1L, "ana", "El que organizó es un idiota");
        ComentarioDto deAdmin = comunidad.comentar(1L, "admin", "El que organizó es un idiota");

        assertThat(deUsuario.estado()).isEqualTo("PENDIENTE");
        assertThat(deAdmin.estado()).isEqualTo(deUsuario.estado());
    }

    /** Nombres con tildes, eñes, apostrofos o de origen mapuche, vietnamita o nordico se aceptan igual. */
    @ParameterizedTest
    @ValueSource(strings = {"José Ñancupil", "Lautaro Huenchumilla", "María-Jesús O'Ryan", "Nguyễn Văn An",
        "Zoë Ångström", "Ana"})
    void nombresDeCualquierOrigenSonValidos(String nombre) {
        assertThat(validador.validate(new RegistroRequest(nombre, "jugador_1", "jugador@correo.cl", "ClaveSegura2026")))
                .isEmpty();
        assertThat(validador.validate(new NuevoUsuarioRequest(nombre, "jugador_1", "jugador@correo.cl",
                "ClaveSegura2026", "USER"))).isEmpty();
    }

    /** El panel de administracion muestra lo necesario para gestionar cuentas, nunca la contrasena ni su hash. */
    @Test
    void elPanelDeAdministracionNoExponeLaContrasena() {
        Usuario u = cuenta(5, "diego", "USER");
        u.setPasswordHash("$2a$10$hashSecretoDePrueba");

        UsuarioAdminDto vista = UsuarioAdminDto.de(u);

        assertThat(Arrays.stream(UsuarioAdminDto.class.getRecordComponents()).map(RecordComponent::getName))
                .noneMatch(c -> c.toLowerCase().contains("password") || c.toLowerCase().contains("hash")
                        || c.toLowerCase().contains("clave"));
        assertThat(vista.toString()).doesNotContain("hashSecretoDePrueba");
    }

    /** La cola de moderacion cuenta las denuncias por motivo, pero no dice quien denuncio: asi se evitan represalias. */
    @Test
    void laColaDeModeracionNoMuestraQuienDenuncio() {
        Evento evento = mock(Evento.class);
        when(evento.getNombre()).thenReturn("Copa Valparaíso");
        Comentario comentario = new Comentario(evento, cuenta(1, "ana", "USER"), "Nos vemos en la final",
                LocalDateTime.now());
        Usuario denunciante = cuenta(2, "diego", "USER");

        ComentarioModeracion vista = ComentarioModeracion.de(comentario,
                List.of(new Denuncia(comentario, denunciante, MotivoDenuncia.OFENSIVO, LocalDateTime.now())));

        assertThat(vista.totalDenuncias()).isEqualTo(1);
        assertThat(vista.denuncias()).containsEntry(MotivoDenuncia.OFENSIVO, 1L);
        assertThat(vista.toString()).doesNotContain("diego");
    }

    private static Usuario cuenta(long id, String username, String rol) {
        Usuario u = new Usuario(username, username + "@correo.cl", username, "hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
