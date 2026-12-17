package com.duoc.seguridadcalidad.api.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Tokens que ya no sirven aunque su firma y su expiracion sigan vigentes.
 * <ul>
 *     <li>Por token (jti): el que se cambio por uno nuevo al renovar sigue sirviendo 30 segundos para las peticiones
 *     que ya iban en camino, pero no se puede renovar de nuevo.</li>
 *     <li>Por sesion (sid): al salir, o si alguien intenta renovar dos veces con el mismo token (señal de que lo
 *     copiaron), se corta toda la cadena de tokens de esa sesion.</li>
 * </ul>
 * Cada entrada se guarda solo hasta que su token o su sesion expiran. Si el backend se reinicia la lista se pierde,
 * pero {@link JwtService} tambien rechaza los tokens emitidos antes del arranque, asi que ninguno vuelve a servir.
 */
@Component
public class TokensRevocados {

    /** Tiempo que el token anterior sigue sirviendo despues de renovarlo. */
    static final Duration GRACIA = Duration.ofSeconds(30);

    private record Entrada(Instant expira, Instant validoHasta) {
    }

    private final Map<String, Entrada> tokens = new ConcurrentHashMap<>();
    private final Map<String, Instant> sesiones = new ConcurrentHashMap<>();
    private final Clock reloj;

    @Autowired
    public TokensRevocados() {
        this(Clock.systemUTC());
    }

    TokensRevocados(Clock reloj) {
        this.reloj = reloj;
    }

    /**
     * Marca el token como ya renovado. Devuelve false si ya lo estaba: el mismo token se uso dos veces para renovar,
     * y quien llama debe cortar la sesion completa.
     */
    public boolean marcarRenovado(String jti, Instant expira) {
        limpiarVencidos();
        Instant ahora = reloj.instant();
        return tokens.putIfAbsent(jti, new Entrada(expira, ahora.plus(GRACIA))) == null;
    }

    /** Revoca el token desde ya, sin gracia (por ejemplo al salir). */
    public void revocar(String jti, Instant expira) {
        limpiarVencidos();
        tokens.put(jti, new Entrada(expira, reloj.instant()));
    }

    /** Revoca todos los tokens de una sesion hasta que la sesion termine. */
    public void revocarSesion(String sid, Instant finSesion) {
        if (sid != null) {
            limpiarVencidos();
            sesiones.put(sid, finSesion);
        }
    }

    /** true si el token ya se cambio por otro o se revoco, aunque todavia este en su gracia. */
    public boolean usado(String jti) {
        return jti != null && tokens.containsKey(jti);
    }

    public boolean revocado(String jti, String sid) {
        if (sid != null && sesiones.containsKey(sid)) {
            return true;
        }
        Entrada e = jti == null ? null : tokens.get(jti);
        return e != null && !reloj.instant().isBefore(e.validoHasta());
    }

    int cantidad() {
        return tokens.size() + sesiones.size();
    }

    private void limpiarVencidos() {
        Instant ahora = reloj.instant();
        tokens.values().removeIf(e -> e.expira().isBefore(ahora));
        sesiones.values().removeIf(fin -> fin.isBefore(ahora));
    }
}
