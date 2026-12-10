package com.duoc.seguridadcalidad.api.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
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
    /** Celular chileno con o sin separadores: 912345678, 9 1234 5678, 9 12 34 56 78, +56 9 1234 5678. */
    private static final Pattern TELEFONO = Pattern.compile("(?<!\\d)(\\+?56[\\s.-]?)?9(?:[\\s.-]?\\d){8}(?!\\d)");
    /** Tildes y otras marcas que quedan sueltas al descomponer (NFKD), y caracteres invisibles (ancho cero). */
    private static final Pattern MARCAS_E_INVISIBLES = Pattern.compile("[\\p{M}\\p{Cf}]");
    private static final Pattern NO_LETRAS = Pattern.compile("[^a-z]+");
    /** Dos o mas palabras de una sola letra seguidas ("i d i o t a"), que se vuelven a juntar. */
    private static final Pattern LETRAS_SUELTAS = Pattern.compile("(?<![a-z])[a-z](?: [a-z])+(?![a-z])");

    private final Pattern ofensivos;
    private final Pattern ilegales;

    public FiltroComentarios() {
        this(leer("moderacion/ofensivos.txt"), leer("moderacion/ilegales.txt"));
    }

    FiltroComentarios(List<String> ofensivos, List<String> ilegales) {
        this.ofensivos = patron(ofensivos);
        this.ilegales = patron(ilegales);
    }

    /** Devuelve el motivo para retener el comentario, o vacio si se puede publicar. */
    public Optional<String> revisar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        List<String> versiones = versiones(normalizar(texto));
        if (contiene(versiones, ilegales)) {
            return Optional.of(MOTIVO_ILEGAL);
        }
        if (contiene(versiones, ofensivos)) {
            return Optional.of(MOTIVO_OFENSIVO);
        }
        if (RUT.matcher(texto).find() || TELEFONO.matcher(texto).find()) {
            return Optional.of(MOTIVO_DATOS);
        }
        return Optional.empty();
    }

    private static boolean contiene(List<String> versiones, Pattern terminos) {
        return terminos != null && versiones.stream().anyMatch(v -> terminos.matcher(v).find());
    }

    /**
     * El texto normalizado, el mismo texto con las letras sueltas juntas ("i d i o t a") y cada par de palabras
     * vecinas pegadas, para cuando una palabra se parte con un punto o un espacio ("idi.ota", "es tupido").
     */
    static List<String> versiones(String normal) {
        List<String> versiones = new ArrayList<>();
        versiones.add(normal);
        Matcher sueltas = LETRAS_SUELTAS.matcher(normal);
        String juntas = sueltas.replaceAll(m -> m.group().replace(" ", ""));
        if (!juntas.equals(normal)) {
            versiones.add(juntas);
        }
        String[] palabras = normal.split(" ");
        for (int i = 0; i + 1 < palabras.length; i++) {
            versiones.add(palabras[i] + palabras[i + 1]);
        }
        return versiones;
    }

    /**
     * Un solo patron con todos los terminos. Cada termino tiene que aparecer como palabra completa (o en plural),
     * y cada letra puede venir repetida ("idiotaaa"); una letra doble del termino exige al menos dos ("perra"
     * no se confunde con "pera").
     */
    static Pattern patron(List<String> terminos) {
        List<String> partes = terminos.stream().map(FiltroComentarios::normalizar).filter(t -> !t.isBlank())
                .distinct().map(FiltroComentarios::letrasRepetibles).toList();
        if (partes.isEmpty()) {
            return null;
        }
        return Pattern.compile("(?<![a-z])(?:" + String.join("|", partes) + ")(?:e?s)?(?![a-z])");
    }

    private static String letrasRepetibles(String termino) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < termino.length()) {
            char c = termino.charAt(i);
            int j = i;
            while (j < termino.length() && termino.charAt(j) == c) {
                j++;
            }
            if (c == ' ') {
                sb.append(" ?");
            } else {
                sb.append(c).append(j - i == 1 ? "+" : "{" + (j - i) + ",}");
            }
            i = j;
        }
        return sb.toString();
    }

    /**
     * Minusculas sin tildes; las letras de ancho completo y otras variantes Unicode quedan como la letra comun
     * (NFKD), se quitan los caracteres invisibles, las letras cirilicas y griegas que se ven iguales a las
     * latinas pasan a la latina, y los numeros y simbolos que imitan letras pasan a la letra (1d10t4). Todo lo
     * que no es letra queda como un solo espacio.
     */
    static String normalizar(String texto) {
        String base = Normalizer.normalize(texto, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        base = MARCAS_E_INVISIBLES.matcher(base).replaceAll("");
        StringBuilder sb = new StringBuilder(base.length());
        for (char c : base.toCharArray()) {
            sb.append(switch (c) {
                case '4', '@', 'а', 'α' -> 'a';
                case '3', 'е', 'ε' -> 'e';
                case '1', '!', 'і', 'ι' -> 'i';
                case '0', 'о', 'ο' -> 'o';
                case '5', '$', 'ѕ' -> 's';
                case '7', 'τ' -> 't';
                case 'с' -> 'c';
                case 'р', 'ρ' -> 'p';
                case 'у' -> 'y';
                case 'х', 'χ' -> 'x';
                case 'к', 'κ' -> 'k';
                case 'ј' -> 'j';
                case 'ԁ' -> 'd';
                case 'ν' -> 'v';
                default -> c;
            });
        }
        return NO_LETRAS.matcher(sb).replaceAll(" ").trim();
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
