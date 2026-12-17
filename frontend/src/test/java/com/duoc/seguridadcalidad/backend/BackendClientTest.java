package com.duoc.seguridadcalidad.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withRawStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.duoc.seguridadcalidad.backend.Dtos.ColaModeracion;
import com.duoc.seguridadcalidad.backend.Dtos.EventoDetalle;
import com.duoc.seguridadcalidad.backend.Dtos.EventoResumen;
import com.duoc.seguridadcalidad.backend.Dtos.Filtros;
import com.duoc.seguridadcalidad.backend.Dtos.LoginResponse;
import com.duoc.seguridadcalidad.backend.Dtos.Medio;
import com.duoc.seguridadcalidad.backend.Dtos.Portada;
import com.duoc.seguridadcalidad.backend.Dtos.UsuarioAdmin;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

/** Peticiones que el frontend envia a la API del backend y como interpreta sus respuestas. */
class BackendClientTest {

    static final String API = "http://api.test";
    static final String TOKEN = "jwt-ana";
    static final String BEARER = "Bearer " + TOKEN;

    static final String EVENTO_JSON = """
            {"id":1,"nombre":"Santiago Gaming Fest 2026","videojuego":"Varios","categoria":"Convención",
             "modalidad":"PRESENCIAL","pais":"Chile","ciudad":"Santiago","fechaHora":"2026-11-14T10:00:00",
             "resumen":"La convención gamer","popularidad":980,"destacado":true,"portada":"/img/eventos/evento-1-a.svg"}
            """;

    static final String USUARIO_JSON = """
            {"id":5,"username":"ana","email":"ana@eventosgamer.cl","nombre":"Ana Rojas","rol":"USER","activo":true,
             "creadoEn":"2026-10-01T09:30:00","version":4}
            """;

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
    private final BackendClient cliente = new BackendClient(builder, API);

    @AfterEach
    void todasLasPeticionesEsperadasSeEnviaron() {
        servidor.verify();
    }

    @Test
    void loginEnviaLasCredencialesEnJsonYLaIpRealDelVisitante() {
        servidor.expect(requestTo(API + "/api/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header("X-Forwarded-For", "203.0.113.7"))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andExpect(jsonPath("$.username").value("ana@eventosgamer.cl"))
                .andExpect(jsonPath("$.password").value("Gamer2026!"))
                .andRespond(withSuccess("""
                        {"token":"jwt-ana","tipo":"Bearer","expiraEnSegundos":1800,"username":"ana",
                         "nombre":"Ana Rojas","rol":"USER"}
                        """, MediaType.APPLICATION_JSON));

        Optional<LoginResponse> respuesta = cliente.login("ana@eventosgamer.cl", "Gamer2026!", "203.0.113.7");

        assertThat(respuesta).contains(new LoginResponse("jwt-ana", "Bearer", 1800, "ana", "Ana Rojas", "USER"));
    }

    @Test
    void loginSinIpConocidaNoInventaLaCabeceraXForwardedFor() {
        servidor.expect(requestTo(API + "/api/auth/login"))
                .andExpect(headerDoesNotExist("X-Forwarded-For"))
                .andRespond(withSuccess("""
                        {"token":"jwt-admin","tipo":"Bearer","expiraEnSegundos":1800,"username":"admin",
                         "nombre":"Admin","rol":"ADMIN"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(cliente.login("admin", "Admin2026!", null)).map(LoginResponse::rol).contains("ADMIN");
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 429})
    void loginRechazadoOBloqueadoDevuelveVacio(int status) {
        servidor.expect(requestTo(API + "/api/auth/login")).andRespond(withRawStatus(status));

        assertThat(cliente.login("ana", "incorrecta", "203.0.113.7")).isEmpty();
    }

    @Test
    void loginConOtroErrorDelClientePropagaLaExcepcion() {
        servidor.expect(requestTo(API + "/api/auth/login")).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> cliente.login("ana", "Gamer2026!", null))
                .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void loginConElBackendCaidoNoSeConfundeConCredencialesInvalidas() {
        servidor.expect(requestTo(API + "/api/auth/login")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> cliente.login("ana", "Gamer2026!", null))
                .isInstanceOf(HttpServerErrorException.ServiceUnavailable.class);
    }

    @Test
    void portadaSeConsultaSinTokenYSeLeeCompleta() {
        servidor.expect(requestTo(API + "/api/portada"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess("{\"recientes\":[" + EVENTO_JSON + "],\"populares\":[],\"destacados\":[],"
                        + "\"banners\":[{\"marca\":\"NeonByte\",\"mensaje\":\"Periféricos para ganar\","
                        + "\"rubro\":\"Periféricos\"}],\"compartidos\":[{\"eventoId\":1,\"evento\":\"Fest\","
                        + "\"usuario\":\"diego\",\"mensaje\":\"Vamos\",\"fecha\":\"2026-11-02T18:00:00\"}]}",
                        MediaType.APPLICATION_JSON));

        Portada portada = cliente.portada();

        assertThat(portada.recientes()).singleElement().satisfies(e -> {
            assertThat(e.nombre()).isEqualTo("Santiago Gaming Fest 2026");
            assertThat(e.fechaHora()).isEqualTo(LocalDateTime.of(2026, 11, 14, 10, 0));
        });
        assertThat(portada.banners()).extracting(Dtos.Banner::marca).containsExactly("NeonByte");
        assertThat(portada.compartidos()).extracting(Dtos.Compartido::usuario).containsExactly("diego");
    }

    @Test
    void filtrosSeConsultanSinToken() {
        servidor.expect(requestTo(API + "/api/eventos/filtros"))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess("{\"videojuegos\":[\"Tekken 8\"],\"categorias\":[\"Torneo\"],"
                        + "\"paises\":[\"Chile\"],\"ciudades\":[\"Santiago\"],\"categoriasPublicables\":[\"Torneo\"]}",
                        MediaType.APPLICATION_JSON));

        assertThat(cliente.filtros()).isEqualTo(new Filtros(List.of("Tekken 8"), List.of("Torneo"), List.of("Chile"),
                List.of("Santiago"), List.of("Torneo")));
    }

    @Test
    void buscarEnviaSoloLosFiltrosConValorYLosCodificaCompletos() {
        Map<String, String> filtros = new LinkedHashMap<>();
        filtros.put("nombre", "Copa #1 & más");
        filtros.put("videojuego", "");
        filtros.put("categoria", null);
        filtros.put("lugar", "   ");
        filtros.put("modalidad", "ONLINE");
        servidor.expect(requestTo(API + "/api/eventos?nombre=Copa%20%231%20%26%20m%C3%A1s&modalidad=ONLINE"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[" + EVENTO_JSON + "]", MediaType.APPLICATION_JSON));

        List<EventoResumen> eventos = cliente.buscar(filtros);

        assertThat(eventos).extracting(EventoResumen::id).containsExactly(1L);
    }

    @Test
    void buscarSinCuerpoEnLaRespuestaDevuelveListaVacia() {
        servidor.expect(requestTo(API + "/api/eventos")).andRespond(withNoContent());

        assertThat(cliente.buscar(Map.of())).isEmpty();
    }

    @Test
    void detalleEnviaElTokenDeLaSesion() {
        servidor.expect(requestTo(API + "/api/eventos/1"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("""
                        {"id":1,"nombre":"Fest","modalidad":"ONLINE","pais":"Chile","popularidad":10,
                         "editable":false,"fotos":[],"medios":[{"id":5,"tipo":"VIDEO","descripcion":"Final"}],
                         "comunidad":{"promedio":4.5,"totalValoraciones":2,"comentarios":[],"compartidos":1}}
                        """, MediaType.APPLICATION_JSON));

        Optional<EventoDetalle> detalle = cliente.detalle(1L, TOKEN);

        assertThat(detalle).hasValueSatisfying(d -> {
            assertThat(d.online()).isTrue();
            assertThat(d.medios()).singleElement().satisfies(m -> assertThat(m.video()).isTrue());
            assertThat(d.comunidad().promedio()).isEqualTo(4.5);
        });
    }

    @Test
    void detalleDeUnEventoInexistenteDevuelveVacio() {
        servidor.expect(requestTo(API + "/api/eventos/999")).andRespond(withResourceNotFound());

        assertThat(cliente.detalle(999L, TOKEN)).isEmpty();
    }

    @Test
    void detalleConTokenRechazadoPropagaEl401() {
        servidor.expect(requestTo(API + "/api/eventos/1")).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> cliente.detalle(1L, TOKEN)).isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void yoDevuelveElUsuarioDelToken() {
        servidor.expect(requestTo(API + "/api/usuarios/me"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("{\"username\":\"ana\",\"email\":\"ana@eventosgamer.cl\",\"nombre\":\"Ana Rojas\","
                        + "\"rol\":\"USER\",\"juegosInteres\":\"Tekken 8\",\"avatar\":\"corona\",\"notifEventos\":true,"
                        + "\"notifComentarios\":false}", MediaType.APPLICATION_JSON));

        assertThat(cliente.yo(TOKEN).juegosInteres()).isEqualTo("Tekken 8");
    }

    @Test
    void usuariosConBusquedaRecortaYCodificaElTexto() {
        servidor.expect(requestTo(API + "/api/admin/usuarios?q=ana%20rojas%26rol%3DADMIN"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("[" + USUARIO_JSON + "]", MediaType.APPLICATION_JSON));

        List<UsuarioAdmin> usuarios = cliente.usuarios("  ana rojas&rol=ADMIN ", TOKEN);

        assertThat(usuarios).singleElement().satisfies(u -> {
            assertThat(u.username()).isEqualTo("ana");
            assertThat(u.admin()).isFalse();
            assertThat(u.creadoEn()).isEqualTo(LocalDateTime.of(2026, 10, 1, 9, 30));
        });
    }

    @Test
    void usuariosSinBusquedaNoEnviaElParametroQ() {
        servidor.expect(requestTo(API + "/api/admin/usuarios"))
                .andRespond(withSuccess("[" + USUARIO_JSON + "]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/admin/usuarios")).andRespond(withNoContent());

        assertThat(cliente.usuarios(null, TOKEN)).hasSize(1);
        assertThat(cliente.usuarios("   ", TOKEN)).isEmpty();
    }

    @Test
    void usuarioPorIdUsaElTokenDelAdministrador() {
        servidor.expect(requestTo(API + "/api/admin/usuarios/5"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess(USUARIO_JSON, MediaType.APPLICATION_JSON));

        assertThat(cliente.usuario(5L, TOKEN)).extracting("email", "version").containsExactly("ana@eventosgamer.cl", 4L);
    }

    @Test
    void crearUsuarioEnviaLosDatosComoJson() {
        servidor.expect(requestTo(API + "/api/admin/usuarios"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(content().json("{\"username\":\"camila\",\"rol\":\"ADMIN\"}", JsonCompareMode.STRICT))
                .andRespond(withSuccess(USUARIO_JSON.replace("\"ana\"", "\"camila\""), MediaType.APPLICATION_JSON));

        UsuarioAdmin creado = cliente.crearUsuario(Map.of("username", "camila", "rol", "ADMIN"), TOKEN);

        assertThat(creado.username()).isEqualTo("camila");
    }

    @Test
    void crearUsuarioDuplicadoLanzaRechazoConElMensajeYLosCamposDeLaApi() {
        servidor.expect(requestTo(API + "/api/admin/usuarios"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON).body("""
                        {"status":409,"mensaje":"El correo ya está registrado",
                         "errores":{"email":"Ya existe una cuenta con ese correo"}}
                        """));

        assertThatThrownBy(() -> cliente.crearUsuario(Map.of("email", "ana@eventosgamer.cl"), TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(409);
                    assertThat(e.getMessage()).isEqualTo("El correo ya está registrado");
                    assertThat(e.getErrores()).containsEntry("email", "Ya existe una cuenta con ese correo");
                });
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 409, 413, 429})
    void losRechazosConMensajeSeTraducenARechazoBackend(int status) {
        servidor.expect(requestTo(API + "/api/eventos"))
                .andRespond(withRawStatus(status).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":" + status + ",\"mensaje\":\"Revisa los datos\"}"));

        assertThatThrownBy(() -> cliente.publicar(Map.of("nombre", "Copa"), TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(status);
                    assertThat(e.getMessage()).isEqualTo("Revisa los datos");
                    assertThat(e.getErrores()).isEmpty();
                });
    }

    @Test
    void rechazoSinCuerpoUsaUnMensajeGenerico() {
        servidor.expect(requestTo(API + "/api/eventos")).andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> cliente.publicar(Map.of(), TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class, e -> {
                    assertThat(e.getMessage()).isEqualTo("No se pudo completar la operación");
                    assertThat(e.getErrores()).isEmpty();
                });
    }

    @Test
    void rechazoConCuerpoQueNoEsJsonNoExponeElHtmlDelBackend() {
        servidor.expect(requestTo(API + "/api/eventos"))
                .andRespond(withStatus(HttpStatus.PAYLOAD_TOO_LARGE).contentType(MediaType.TEXT_HTML)
                        .body("<html><body>Tomcat 413</body></html>"));

        assertThatThrownBy(() -> cliente.publicar(Map.of(), TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(413);
                    assertThat(e.getMessage()).isEqualTo("No se pudo completar la operación");
                });
    }

    @Test
    void rechazoSinMensajeConservaLosErroresDeCadaCampo() {
        servidor.expect(requestTo(API + "/api/eventos"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"errores\":{\"fechaHora\":\"La fecha debe ser futura\"}}"));

        assertThatThrownBy(() -> cliente.publicar(Map.of(), TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class, e -> {
                    assertThat(e.getMessage()).isEqualTo("No se pudo completar la operación");
                    assertThat(e.getErrores()).containsEntry("fechaHora", "La fecha debe ser futura");
                });
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 404})
    void losErroresDeAccesoNoSeConviertenEnRechazo(int status) {
        servidor.expect(requestTo(API + "/api/admin/usuarios")).andRespond(withRawStatus(status));

        assertThatThrownBy(() -> cliente.crearUsuario(Map.of(), TOKEN))
                .isInstanceOf(HttpClientErrorException.class)
                .isNotInstanceOf(RechazoBackendException.class)
                .extracting(e -> ((HttpClientErrorException) e).getStatusCode().value()).isEqualTo(status);
    }

    @Test
    void unErrorDelServidorNoSeConvierteEnRechazo() {
        servidor.expect(requestTo(API + "/api/eventos")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> cliente.publicar(Map.of(), TOKEN)).isInstanceOf(HttpServerErrorException.class);
    }

    @Test
    void actualizarUsuarioUsaPutConLosDatosNuevos() {
        servidor.expect(requestTo(API + "/api/admin/usuarios/5"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(jsonPath("$.activo").value(false))
                .andRespond(withSuccess(USUARIO_JSON.replace("true", "false"), MediaType.APPLICATION_JSON));

        assertThat(cliente.actualizarUsuario(5L, Map.of("activo", false), TOKEN).activo()).isFalse();
    }

    @Test
    void cambiarClaveEnviaSoloLaContrasenaNueva() {
        servidor.expect(requestTo(API + "/api/admin/usuarios/5/clave"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(content().json("{\"password\":\"NuevaClave2026\"}", JsonCompareMode.STRICT))
                .andRespond(withNoContent());

        cliente.cambiarClave(5L, "NuevaClave2026", TOKEN);
    }

    @Test
    void cambiarClaveDebilLanzaRechazo() {
        servidor.expect(requestTo(API + "/api/admin/usuarios/5/clave"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"mensaje\":\"Hay datos inválidos\",\"errores\":{\"password\":\"Muy corta\"}}"));

        assertThatThrownBy(() -> cliente.cambiarClave(5L, "corta", TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class,
                        e -> assertThat(e.getErrores()).containsEntry("password", "Muy corta"));
    }

    @Test
    void moderacionPideLaVistaElegida() {
        servidor.expect(requestTo(API + "/api/admin/comentarios?vista=DENUNCIADOS"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("""
                        {"vista":"DENUNCIADOS","pendientes":2,"denunciados":1,"rechazados":0,"comentarios":[
                          {"id":7,"eventoId":1,"evento":"Fest","autor":"diego","texto":"Hola","fecha":"2026-11-03T21:14:00",
                           "estado":"PUBLICADO","denuncias":{"OFENSIVO":2},"totalDenuncias":2}]}
                        """, MediaType.APPLICATION_JSON));

        ColaModeracion cola = cliente.moderacion("DENUNCIADOS", TOKEN);

        assertThat(cola.denunciados()).isEqualTo(1);
        assertThat(cola.comentarios()).singleElement()
                .satisfies(c -> assertThat(c.denuncias()).containsEntry("OFENSIVO", 2L));
    }

    @Test
    void moderarEnviaLaAccionEnLaRuta() {
        servidor.expect(requestTo(API + "/api/admin/comentarios/7/rechazar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withNoContent());

        cliente.moderar(7L, "rechazar", TOKEN);
    }

    @Test
    void eliminarComentarioModeradoUsaDelete() {
        servidor.expect(requestTo(API + "/api/admin/comentarios/7"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withNoContent());

        cliente.eliminarComentarioModerado(7L, TOKEN);
    }

    @Test
    void denunciarEnviaElMotivoYDevuelveSiElComentarioQuedoOculto() {
        servidor.expect(requestTo(API + "/api/eventos/1/comentarios/7/denuncias"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(jsonPath("$.motivo").value("OFENSIVO"))
                .andRespond(withSuccess("{\"comentarioOculto\":true}", MediaType.APPLICATION_JSON));

        assertThat(cliente.denunciar(1L, 7L, "OFENSIVO", TOKEN).comentarioOculto()).isTrue();
    }

    @Test
    void registrarEsPublicoYReenviaLaIpDelVisitante() {
        servidor.expect(requestTo(API + "/api/auth/registro"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andExpect(header("X-Forwarded-For", "203.0.113.7"))
                .andExpect(jsonPath("$.username").value("camila"))
                .andRespond(withSuccess("{\"username\":\"camila\",\"nombre\":\"Camila Soto\"}",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/auth/registro"))
                .andExpect(headerDoesNotExist("X-Forwarded-For"))
                .andRespond(withSuccess("{\"username\":\"diego\",\"nombre\":\"Diego\"}", MediaType.APPLICATION_JSON));

        assertThat(cliente.registrar(Map.of("username", "camila"), "203.0.113.7").nombre()).isEqualTo("Camila Soto");
        assertThat(cliente.registrar(Map.of("username", "diego"), null).username()).isEqualTo("diego");
    }

    @Test
    void registroDuplicadoLanzaRechazo() {
        servidor.expect(requestTo(API + "/api/auth/registro"))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":409,\"mensaje\":\"El nombre de usuario ya está registrado\"}"));

        assertThatThrownBy(() -> cliente.registrar(Map.of("username", "ana"), null))
                .isInstanceOf(RechazoBackendException.class)
                .hasMessage("El nombre de usuario ya está registrado");
    }

    @Test
    void publicarDevuelveElEventoCreado() {
        servidor.expect(requestTo(API + "/api/eventos"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(jsonPath("$.nombre").value("Copa Quinta"))
                .andRespond(withSuccess(EVENTO_JSON.replace("\"id\":1", "\"id\":11"), MediaType.APPLICATION_JSON));

        assertThat(cliente.publicar(Map.of("nombre", "Copa Quinta"), TOKEN).id()).isEqualTo(11L);
    }

    @Test
    void misEventosUsaElTokenYToleraUnaRespuestaVacia() {
        servidor.expect(requestTo(API + "/api/eventos/mios"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("[" + EVENTO_JSON + "]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/eventos/mios")).andRespond(withNoContent());

        assertThat(cliente.misEventos(TOKEN)).extracting(EventoResumen::lugar).containsExactly("Santiago, Chile");
        assertThat(cliente.misEventos(TOKEN)).isEmpty();
    }

    @Test
    void subirMedioReenviaElArchivoConUnNombreFijo() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "../../etc/passwd.png", "image/png",
                new byte[] {(byte) 0x89, 'P', 'N', 'G'});
        servidor.expect(requestTo(API + "/api/eventos/2/medios"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(request -> assertThat(((MockClientHttpRequest) request).getBodyAsString())
                        .contains("name=\"archivo\"; filename=\"archivo\"")
                        .contains("name=\"descripcion\"")
                        .contains("Afiche")
                        .doesNotContain("passwd"))
                .andRespond(withSuccess("{\"id\":9,\"tipo\":\"FOTO\",\"descripcion\":\"Afiche\"}",
                        MediaType.APPLICATION_JSON));

        Medio medio = cliente.subirMedio(2L, archivo, "Afiche", TOKEN);

        assertThat(medio).isEqualTo(new Medio(9L, "FOTO", "Afiche"));
        assertThat(medio.video()).isFalse();
    }

    @Test
    void subirMedioSinDescripcionEnviaElCampoVacio() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "clip.mp4", "video/mp4", new byte[] {1, 2, 3});
        servidor.expect(requestTo(API + "/api/eventos/2/medios"))
                .andExpect(content().multipartDataContains(Map.of("descripcion", "")))
                .andRespond(withSuccess("{\"id\":10,\"tipo\":\"VIDEO\",\"descripcion\":\"\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(cliente.subirMedio(2L, archivo, null, TOKEN).video()).isTrue();
    }

    @Test
    void subirMedioConTipoNoPermitidoLanzaRechazo() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "a.gif", "image/gif", new byte[] {1});
        servidor.expect(requestTo(API + "/api/eventos/2/medios"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"mensaje\":\"Solo se aceptan fotos JPG, PNG o WebP y videos MP4 o WebM\"}"));

        assertThatThrownBy(() -> cliente.subirMedio(2L, archivo, "", TOKEN))
                .isInstanceOf(RechazoBackendException.class)
                .hasMessageContaining("Solo se aceptan");
    }

    @Test
    void transmitirMedioCopiaElArchivoYLasCabecerasPermitidas() throws Exception {
        byte[] foto = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.setContentLength(foto.length);
        cabeceras.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        cabeceras.set("X-Interno", "no-se-reenvia");
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(headerDoesNotExist(HttpHeaders.RANGE))
                .andRespond(withSuccess(foto, MediaType.IMAGE_PNG).headers(cabeceras));
        MockHttpServletResponse destino = new MockHttpServletResponse();

        cliente.transmitirMedio(2L, 5L, TOKEN, null, destino);

        assertThat(destino.getStatus()).isEqualTo(200);
        assertThat(destino.getContentType()).isEqualTo("image/png");
        assertThat(destino.getContentAsByteArray()).isEqualTo(foto);
        assertThat(destino.getHeader(HttpHeaders.CONTENT_LENGTH)).isEqualTo(String.valueOf(foto.length));
        assertThat(destino.getHeader(HttpHeaders.ACCEPT_RANGES)).isEqualTo("bytes");
        assertThat(destino.getHeader(HttpHeaders.CONTENT_RANGE)).isNull();
        assertThat(destino.getHeader(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("inline");
        assertThat(destino.getHeader(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        assertThat(destino.getHeader("X-Interno")).isNull();
    }

    @Test
    void transmitirMedioReenviaElRangoParaAdelantarUnVideo() throws Exception {
        HttpHeaders cabeceras = new HttpHeaders();
        cabeceras.set(HttpHeaders.CONTENT_RANGE, "bytes 0-1/4");
        servidor.expect(requestTo(API + "/api/eventos/2/medios/6"))
                .andExpect(header(HttpHeaders.RANGE, "bytes=0-1"))
                .andRespond(withStatus(HttpStatus.PARTIAL_CONTENT).contentType(MediaType.parseMediaType(
                        "video/mp4; codecs=avc1")).headers(cabeceras).body(new byte[] {0, 1}));
        MockHttpServletResponse destino = new MockHttpServletResponse();

        cliente.transmitirMedio(2L, 6L, TOKEN, "bytes=0-1", destino);

        assertThat(destino.getStatus()).isEqualTo(206);
        assertThat(destino.getContentType()).isEqualTo("video/mp4");
        assertThat(destino.getHeader(HttpHeaders.CONTENT_RANGE)).isEqualTo("bytes 0-1/4");
        assertThat(destino.getContentAsByteArray()).containsExactly(0, 1);
    }

    @Test
    void transmitirMedioDescartaUnRangoQueNoEsDeBytes() {
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5"))
                .andExpect(headerDoesNotExist(HttpHeaders.RANGE))
                .andRespond(withSuccess(new byte[] {1}, MediaType.IMAGE_JPEG));

        cliente.transmitirMedio(2L, 5L, TOKEN, "items=0-1", new MockHttpServletResponse());
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 404, 416})
    void transmitirMedioRespetaLosErroresDeAccesoDelBackend(int status) {
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5")).andRespond(withRawStatus(status));
        MockHttpServletResponse destino = new MockHttpServletResponse();

        assertThatThrownBy(() -> cliente.transmitirMedio(2L, 5L, TOKEN, null, destino))
                .isInstanceOfSatisfying(HttpClientErrorException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(status));
        assertThat(destino.getContentAsByteArray()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {204, 302, 500})
    void transmitirMedioConOtraRespuestaDelBackendResponde502(int status) {
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5")).andRespond(withRawStatus(status));

        assertThatThrownBy(() -> cliente.transmitirMedio(2L, 5L, TOKEN, null, new MockHttpServletResponse()))
                .isInstanceOfSatisfying(HttpServerErrorException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void transmitirMedioNoReenviaTiposQueElNavegadorPodriaEjecutar() {
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5"))
                .andRespond(withSuccess("<script>alert(1)</script>", MediaType.TEXT_HTML));
        MockHttpServletResponse destino = new MockHttpServletResponse();

        assertThatThrownBy(() -> cliente.transmitirMedio(2L, 5L, TOKEN, null, destino))
                .isInstanceOf(HttpClientErrorException.NotFound.class);
        assertThat(destino.getContentAsByteArray()).isEmpty();
        assertThat(destino.getContentType()).isNull();
    }

    @Test
    void transmitirMedioSinTipoDeContenidoResponde404() {
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5")).andRespond(withSuccess(new byte[] {1}, null));

        assertThatThrownBy(() -> cliente.transmitirMedio(2L, 5L, TOKEN, null, new MockHttpServletResponse()))
                .isInstanceOf(HttpClientErrorException.NotFound.class);
    }

    @Test
    void eliminarMedioUsaDeleteConElToken() {
        servidor.expect(requestTo(API + "/api/eventos/2/medios/5"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withNoContent());

        cliente.eliminarMedio(2L, 5L, TOKEN);
    }

    @Test
    void comentarEnviaElTextoYDevuelveSuEstado() {
        servidor.expect(requestTo(API + "/api/eventos/1/comentarios"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(jsonPath("$.texto").value("¡Nos vemos!"))
                .andRespond(withSuccess("{\"id\":8,\"usuario\":\"ana\",\"texto\":\"¡Nos vemos!\","
                        + "\"fecha\":\"2026-11-03T21:14:00\",\"eliminable\":true,\"estado\":\"PENDIENTE\","
                        + "\"denunciable\":false}", MediaType.APPLICATION_JSON));

        assertThat(cliente.comentar(1L, "¡Nos vemos!", TOKEN).enRevision()).isTrue();
    }

    @Test
    void comentarSinTextoEnviaUnTextoVacioParaQueLaApiLoRechace() {
        servidor.expect(requestTo(API + "/api/eventos/1/comentarios"))
                .andExpect(jsonPath("$.texto").value(""))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"mensaje\":\"El comentario no puede estar vacío\"}"));

        assertThatThrownBy(() -> cliente.comentar(1L, null, TOKEN))
                .isInstanceOf(RechazoBackendException.class)
                .hasMessage("El comentario no puede estar vacío");
    }

    @Test
    void eliminarComentarioUsaDeleteConElToken() {
        servidor.expect(requestTo(API + "/api/eventos/1/comentarios/7"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withNoContent());

        cliente.eliminarComentario(1L, 7L, TOKEN);
    }

    @Test
    void valorarEnviaElPuntajeConPut() {
        servidor.expect(requestTo(API + "/api/eventos/1/valoracion"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(jsonPath("$.puntaje").value(4))
                .andRespond(withNoContent());

        cliente.valorar(1L, 4, TOKEN);
    }

    @Test
    void valorarDemasiadoSeguidoLanzaRechazo() {
        servidor.expect(requestTo(API + "/api/eventos/1/valoracion"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":429,\"mensaje\":\"Espera un momento\"}"));

        assertThatThrownBy(() -> cliente.valorar(1L, 4, TOKEN))
                .isInstanceOfSatisfying(RechazoBackendException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(429);
                    assertThat(e.getMessage()).isEqualTo("Espera un momento");
                });
    }

    @Test
    void compartirSinMensajeEnviaElCampoEnNull() {
        servidor.expect(requestTo(API + "/api/eventos/1/compartidos"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(content().json("{\"mensaje\":null}", JsonCompareMode.STRICT))
                .andRespond(withNoContent());
        servidor.expect(requestTo(API + "/api/eventos/1/compartidos"))
                .andExpect(jsonPath("$.mensaje").value("Vamos"))
                .andRespond(withNoContent());

        cliente.compartir(1L, null, TOKEN);
        cliente.compartir(1L, "Vamos", TOKEN);
    }

    @Test
    void compartirRepetidoLanzaRechazo() {
        servidor.expect(requestTo(API + "/api/eventos/1/compartidos"))
                .andExpect(jsonPath("$.mensaje", nullValue()))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":409,\"mensaje\":\"Ya compartiste este evento\"}"));

        assertThatThrownBy(() -> cliente.compartir(1L, null, TOKEN))
                .isInstanceOf(RechazoBackendException.class)
                .hasMessage("Ya compartiste este evento");
    }

    static final String MARCA_JSON = """
            {"id":3,"marca":"NeonByte","mensaje":"Periféricos","rubro":"Tecnología","activo":true,"enInicio":true,
             "enBusqueda":false,"enEventos":true,"eventos":[{"id":6,"nombre":"Feria Retro","fechaHora":"2026-12-19T11:00:00"}]}
            """;

    @Test
    void renovarCambiaElTokenOVuelveVacioSiLaSesionVencio() {
        servidor.expect(requestTo(API + "/api/auth/renovar"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("{\"token\":\"jwt-nuevo\",\"tipo\":\"Bearer\",\"expiraEnSegundos\":1800,"
                        + "\"username\":\"ana\",\"nombre\":\"Ana\",\"rol\":\"USER\"}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/auth/renovar")).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThat(cliente.renovar(TOKEN)).hasValueSatisfying(r -> assertThat(r.token()).isEqualTo("jwt-nuevo"));
        assertThat(cliente.renovar(TOKEN)).isEmpty();
    }

    @Test
    void salirRevocaElTokenEnElBackend() {
        servidor.expect(requestTo(API + "/api/auth/salir"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withNoContent());
        cliente.salir(TOKEN);
    }

    @Test
    void perfilYAvisos() {
        servidor.expect(requestTo(API + "/api/usuarios/me"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("{\"avatar\":\"nave\"}"))
                .andRespond(withSuccess("{\"username\":\"ana\",\"email\":\"a@c.cl\",\"nombre\":\"Ana\",\"rol\":\"USER\","
                        + "\"juegosInteres\":null,\"avatar\":\"nave\",\"notifEventos\":true,\"notifComentarios\":true}",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/usuarios/me"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"mensaje\":\"Elige uno de los avatares de la lista\"}"));
        servidor.expect(requestTo(API + "/api/usuarios/me/avisos"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("[{\"tipo\":\"EVENTO\",\"texto\":\"Próximo evento de Celeste\",\"eventoId\":9,"
                        + "\"evento\":\"Maratón\",\"fecha\":\"2026-12-27T12:00:00\"}]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/usuarios/me/avisos")).andRespond(withSuccess("null", MediaType.APPLICATION_JSON));

        assertThat(cliente.actualizarPerfil(Map.of("avatar", "nave"), TOKEN).avatar()).isEqualTo("nave");
        assertThatThrownBy(() -> cliente.actualizarPerfil(Map.of("avatar", "x"), TOKEN))
                .isInstanceOf(RechazoBackendException.class).hasMessageContaining("avatares");
        assertThat(cliente.avisos(TOKEN)).singleElement().satisfies(a -> assertThat(a.eventoId()).isEqualTo(9L));
        assertThat(cliente.avisos(TOKEN)).isEmpty();
    }

    @Test
    void publicidadPorSeccionEsPublica() {
        servidor.expect(requestTo(API + "/api/publicidad?seccion=BUSQUEDA"))
                .andExpect(headerDoesNotExist(HttpHeaders.AUTHORIZATION))
                .andRespond(withSuccess("[{\"marca\":\"NeonByte\",\"mensaje\":\"Periféricos\",\"rubro\":\"Tecnología\"}]",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/publicidad?seccion=INICIO")).andRespond(withSuccess("null", MediaType.APPLICATION_JSON));

        assertThat(cliente.publicidad("BUSQUEDA")).extracting(Dtos.Banner::marca).containsExactly("NeonByte");
        assertThat(cliente.publicidad("INICIO")).isEmpty();
    }

    @Test
    void marcasDeLaEmpresa() {
        servidor.expect(requestTo(API + "/api/empresa/marcas")).andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, BEARER))
                .andRespond(withSuccess("[" + MARCA_JSON + "]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/empresa/marcas")).andRespond(withSuccess("null", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/empresa/marcas/3")).andRespond(withSuccess(MARCA_JSON, MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/empresa/marcas/4")).andRespond(withResourceNotFound());
        servidor.expect(requestTo(API + "/api/empresa/marcas")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"marca\":\"NeonByte\"}"))
                .andRespond(withSuccess(MARCA_JSON, MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/empresa/marcas/3")).andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(MARCA_JSON, MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(API + "/api/empresa/marcas/3")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        assertThat(cliente.marcas(TOKEN)).singleElement().satisfies(m -> {
            assertThat(m.marca()).isEqualTo("NeonByte");
            assertThat(m.eventos()).extracting(Dtos.MarcaEvento::id).containsExactly(6L);
        });
        assertThat(cliente.marcas(TOKEN)).isEmpty();
        assertThat(cliente.marca(3L, TOKEN)).isPresent();
        assertThat(cliente.marca(4L, TOKEN)).isEmpty();
        assertThat(cliente.crearMarca(Map.of("marca", "NeonByte"), TOKEN).id()).isEqualTo(3L);
        assertThat(cliente.actualizarMarca(3L, Map.of("marca", "NeonByte"), TOKEN).enEventos()).isTrue();
        cliente.eliminarMarca(3L, TOKEN);
    }

    @Test
    void registroDeEmpresaUsaSuPropiaRuta() {
        servidor.expect(requestTo(API + "/api/auth/registro-empresa"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Forwarded-For", "203.0.113.9"))
                .andRespond(withSuccess("{\"username\":\"pixelco\",\"nombre\":\"Pixel Co\"}", MediaType.APPLICATION_JSON));

        assertThat(cliente.registrarEmpresa(Map.of("username", "pixelco"), "203.0.113.9").nombre()).isEqualTo("Pixel Co");
    }
}
