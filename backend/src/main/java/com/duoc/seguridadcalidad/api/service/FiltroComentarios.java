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
import org.springframework.beans.factory.annotation.Autowired;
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
    /**
     * Celular chileno escrito como se escribe un numero: 912345678, 9 1234 5678, 9.1234.5678, 98765-4321,
     * 9 12 34 56 78 o con +56 adelante. Los grupos tienen que calzar con un celular, asi que una fecha
     * (9-12-2026), una lista de dias con guiones (9-10-11-12-13) o un monto ($900.000.000) no cuentan. Los pares
     * solo se aceptan con espacio o punto; "9 10 11 12 13" se lee igual que un celular y queda en revision.
     */
    private static final Pattern TELEFONO = Pattern.compile("(?<![\\d$])(?<!\\d[.,:/-])(?:\\+?56[\\s.-]?)?9(?:\\d{8}"
            + "|\\d{4}[\\s.-]\\d{4}|([\\s.-])\\d{4}\\1\\d{4}|([\\s.])\\d{2}\\2\\d{2}\\2\\d{2}\\2\\d{2})"
            + "(?!\\d|[.,:/-]\\d)");
    /** Tildes y otras marcas que quedan sueltas al descomponer (NFKD), y caracteres invisibles (ancho cero). */
    private static final Pattern MARCAS_E_INVISIBLES = Pattern.compile("[\\p{M}\\p{Cf}]");
    private static final Pattern NO_LETRAS = Pattern.compile("[^a-z]+");
    /** Lo que no es letra ni espacio: se borra para unir una palabra partida con signos ("idi.ota", "m-a-l"). */
    private static final Pattern SIGNOS = Pattern.compile("[^a-z\\s]+");
    private static final Pattern ESPACIOS = Pattern.compile("\\s+");
    /** Dos o mas palabras de una sola letra seguidas ("i d i o t a"), que se vuelven a juntar. */
    private static final Pattern LETRAS_SUELTAS = Pattern.compile("(?<![a-z])[a-z](?: [a-z])+(?![a-z])");

    private final Pattern ofensivos;
    private final Pattern ilegales;
    /** Los mismos terminos sin exigir borde de palabra, solo para las letras sueltas ("eres i d i o t a y feo"). */
    private final Pattern ofensivosEnLetrasSueltas;
    private final Pattern ilegalesEnLetrasSueltas;

    @Autowired
    public FiltroComentarios() {
        this(leer("moderacion/ofensivos.txt"), leer("moderacion/ilegales.txt"));
    }

    FiltroComentarios(List<String> ofensivos, List<String> ilegales) {
        this.ofensivos = patron(ofensivos, true);
        this.ilegales = patron(ilegales, true);
        this.ofensivosEnLetrasSueltas = patron(ofensivos, false);
        this.ilegalesEnLetrasSueltas = patron(ilegales, false);
    }

    /** Devuelve el motivo para retener el comentario, o vacio si se puede publicar. */
    public Optional<String> revisar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        List<String> versiones = versiones(texto);
        List<String> sueltas = letrasSueltas(normalizar(texto));
        if (contiene(versiones, ilegales) || contiene(sueltas, ilegalesEnLetrasSueltas)) {
            return Optional.of(MOTIVO_ILEGAL);
        }
        if (contiene(versiones, ofensivos) || contiene(sueltas, ofensivosEnLetrasSueltas)) {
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
     * Las formas del texto que se revisan: normalizado, con los signos entre letras borrados ("idi.ota",
     * "i.d.i.o.t.a") y con las letras sueltas juntas ("i d i o t a"). Dos palabras separadas por un espacio no se
     * pegan: "con Mari con" o "el pasto es tupido" son frases normales.
     */
    static List<String> versiones(String texto) {
        String normal = normalizar(texto);
        String sinSignos = ESPACIOS.matcher(SIGNOS.matcher(base(texto)).replaceAll("")).replaceAll(" ").trim();
        String juntas = LETRAS_SUELTAS.matcher(normal).replaceAll(m -> m.group().replace(" ", ""));
        return List.of(normal, sinSignos, juntas).stream().distinct().toList();
    }

    /** Cada tramo de letras sueltas, ya junto ("eres i d i o t a y feo" da "idiotay"). */
    static List<String> letrasSueltas(String normal) {
        List<String> tramos = new ArrayList<>();
        Matcher m = LETRAS_SUELTAS.matcher(normal);
        while (m.find()) {
            tramos.add(m.group().replace(" ", ""));
        }
        return tramos;
    }

    /**
     * Un solo patron con todos los terminos. Con {@code palabraCompleta} cada termino tiene que aparecer como
     * palabra completa (o en plural). Cada letra puede venir repetida ("idiotaaa"); una letra doble del termino
     * exige al menos dos ("perra" no se confunde con "pera").
     */
    static Pattern patron(List<String> terminos, boolean palabraCompleta) {
        List<String> partes = terminos.stream().map(FiltroComentarios::normalizar).filter(t -> !t.isBlank())
                .distinct().map(FiltroComentarios::letrasRepetibles).toList();
        if (partes.isEmpty()) {
            return null;
        }
        String alternativas = "(?:" + String.join("|", partes) + ")";
        return Pattern.compile(palabraCompleta ? "(?<![a-z])" + alternativas + "(?:e?s)?(?![a-z])" : alternativas);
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
        return NO_LETRAS.matcher(base(texto)).replaceAll(" ").trim();
    }

    /** Todo lo de {@link #normalizar} salvo el ultimo paso: los signos y numeros que no imitan letras siguen ahi. */
    private static String base(String texto) {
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
        return sb.toString();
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
