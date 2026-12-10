package com.duoc.seguridadcalidad.api.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;

/** Valida un DTO con las mismas anotaciones que usa la API y devuelve los campos con error. */
final class Validacion {

    private static final Validator VALIDADOR = Validation.buildDefaultValidatorFactory().getValidator();

    private Validacion() {
    }

    static Set<String> camposInvalidos(Object dto) {
        return VALIDADOR.validate(dto).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }
}
