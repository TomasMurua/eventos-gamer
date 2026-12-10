package com.duoc.seguridadcalidad.api.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Revisa un comentario antes de publicarlo. Si encuentra posibles amenazas o contenido ilegal, insultos o
 * datos personales (RUT o telefono), devuelve el motivo y el comentario queda retenido hasta que un
 * administrador lo revise. No borra nada por su cuenta: un falso positivo se aprueba en la moderacion.
 */
@Component
public class FiltroComentarios {

    static final String MOTIVO_ILEGAL = "Filtro automático: posible contenido ilegal o amenaza";
    static final String MOTIVO_OFENSIVO = "Filtro automático: posible lenguaje ofensivo";
    static final String MOTIVO_DATOS = "Filtro automático: posibles datos personales (RUT o teléfono)";

    /** RUT chileno con guion (12.345.678-9 o 12345678-K). */
    private static final Pattern RUT = Pattern.compile("\\b\\d{1,2}\\.?\\d{3}\\.?\\d{3}-[\\dkK]\\b");
    /** Celular chileno: 9 1234 5678, +56 9 1234 5678. */
    private static final Pattern TELEFONO = Pattern.compile("(?<!\\d)(\\+?56[\\s-]?)?9[\\s-]?\\d{4}[\\s-]?\\d{4}(?!\\d)");
    private static final Pattern MARCAS = Pattern.compile("\\p{M}");
    private static final Pattern NO_LETRAS = Pattern.compile("[^a-z]+");
    private static final Pattern REPETIDAS = Pattern.compile("([a-z])\\1+");

    private final List<String> ofensivos;
    private final List<String> ilegales;

    public FiltroComentarios() {
        this(leer("moderacion/ofensivos.txt"), leer("moderacion/ilegales.txt"));
    }

    FiltroComentarios(List<String> ofensivos, List<String> ilegales) {
        this.ofensivos = ofensivos.stream().map(FiltroComentarios::normalizar).filter(t -> !t.isBlank()).toList();
        this.ilegales = ilegales.stream().map(FiltroComentarios::normalizar).filter(t -> !t.isBlank()).toList();
    }

    /** Devuelve el motivo para retener el comentario, o vacio si se puede publicar. */
    public Optional<String> revisar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String normal = " " + normalizar(texto) + " ";
        if (contiene(normal, ilegales)) {
            return Optional.of(MOTIVO_ILEGAL);
        }
        if (contiene(normal, ofensivos)) {
            return Optional.of(MOTIVO_OFENSIVO);
        }
        if (RUT.matcher(texto).find() || TELEFONO.matcher(texto).find()) {
            return Optional.of(MOTIVO_DATOS);
        }
        return Optional.empty();
    }

    /** Cada termino debe aparecer como palabra completa (o en plural), no como parte de otra palabra. */
    private static boolean contiene(String normal, List<String> terminos) {
        for (String t : terminos) {
            if (normal.contains(" " + t + " ") || normal.contains(" " + t + "s ") || normal.contains(" " + t + "es ")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Minusculas, sin tildes, con los numeros y simbolos que imitan letras cambiados por la letra (1d10t4),
     * sin letras repetidas (idiotaaa) y con un solo espacio entre palabras.
     */
    static String normalizar(String texto) {
        String base = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        base = MARCAS.matcher(base).replaceAll("");
        StringBuilder sb = new StringBuilder(base.length());
        for (char c : base.toCharArray()) {
            sb.append(switch (c) {
                case '4', '@' -> 'a';
                case '3' -> 'e';
                case '1', '!' -> 'i';
                case '0' -> 'o';
                case '5', '$' -> 's';
                case '7' -> 't';
                default -> c;
            });
        }
        String letras = NO_LETRAS.matcher(sb).replaceAll(" ").trim();
        return REPETIDAS.matcher(letras).replaceAll("$1");
    }

    static List<String> leer(String ruta) {
        try (InputStream in = new ClassPathResource(ruta).getInputStream();
             BufferedReader lector = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return lector.lines().map(String::trim).filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la lista de moderacion " + ruta, e);
        }
    }
}
