package com.duoc.seguridadcalidad.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolationException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

class ErroresApiTest {

    private final ErroresApi errores = new ErroresApi();

    @Test
    void erroresDeArchivoNoExponenDetallesInternos() {
        var grande = errores.archivoGrande(new MaxUploadSizeExceededException(8));
        assertThat(grande.getStatusCode().value()).isEqualTo(413);
        assertThat(grande.getBody().mensaje()).isEqualTo("El archivo supera el tamaño permitido");

        var roto = errores.multipartInvalido(new MultipartException("detalle interno de Tomcat"));
        assertThat(roto.getStatusCode().value()).isEqualTo(400);
        assertThat(roto.getBody().mensaje()).doesNotContain("Tomcat");
    }
    @Test
    void camposInvalidosDevuelvenUnMensajePorCampoSinElValor() throws Exception {
        BeanPropertyBindingResult resultado = new BeanPropertyBindingResult(new Object(), "registro");
        resultado.addError(new FieldError("registro", "email", "<script>", false, null, null, "correo invalido"));
        resultado.addError(new FieldError("registro", "email", "<script>", false, null, null, "otro mensaje"));
        resultado.addError(new FieldError("registro", "nombre", "x", false, null, null, "muy corto"));
        MethodParameter parametro = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);

        var r = errores.camposInvalidos(new MethodArgumentNotValidException(parametro, resultado));

        assertThat(r.getStatusCode().value()).isEqualTo(400);
        // Solo el primer mensaje de cada campo
        assertThat(r.getBody().errores()).containsEntry("email", "correo invalido").containsEntry("nombre", "muy corto")
                .hasSize(2);
        assertThat(r.getBody().toString()).doesNotContain("<script>");
    }

    @Test
    void parametrosInvalidosNoRepitenElDetalle() {
        var proxy = errores.parametrosInvalidos(
                org.mockito.Mockito.mock(org.springframework.web.method.annotation.HandlerMethodValidationException.class));
        assertThat(proxy.getBody().mensaje()).isEqualTo("Hay parámetros inválidos");
        var r = errores.restriccionesInvalidas(new ConstraintViolationException("listar.q: size must be", Set.of()));
        assertThat(r.getStatusCode().value()).isEqualTo(400);
        assertThat(r.getBody().mensaje()).isEqualTo("Hay parámetros inválidos");
    }
}
