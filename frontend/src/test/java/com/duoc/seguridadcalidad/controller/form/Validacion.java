package com.duoc.seguridadcalidad.controller.form;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;

/** Valida un formulario con las mismas anotaciones que revisa Spring MVC y devuelve los campos con error. */
final class Validacion {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();

    private Validacion() {
    }

    static Set<String> camposInvalidos(Object form) {
        return VALIDADOR.validate(form).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    static Set<String> mensajes(Object form) {
        return VALIDADOR.validate(form).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
    }
}
