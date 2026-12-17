package com.duoc.seguridadcalidad.api.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Identificadores (jti) de los tokens que ya no sirven aunque su firma y su expiracion sigan vigentes: los de una
 * sesion cerrada y los que se cambiaron por uno nuevo al renovar. Cada jti se guarda solo hasta que su token expira
 * (30 minutos como maximo), despues el propio token deja de ser valido y la entrada se borra.
 */
@Component
public class TokensRevocados {

    private final Map<String, Instant> revocados = new ConcurrentHashMap<>();
    private final Clock reloj;

    @Autowired
    public TokensRevocados() {
        this(Clock.systemUTC());
    }

    TokensRevocados(Clock reloj) {
        this.reloj = reloj;
    }

    /**
     * Revoca el token hasta su expiracion. Devuelve false si ya estaba revocado: asi un mismo token no se puede
     * renovar dos veces (si alguien lo copio, solo uno de los dos obtiene el token nuevo).
     */
    public boolean revocar(String jti, Instant expira) {
        limpiarVencidos();
        return revocados.putIfAbsent(jti, expira) == null;
    }

    public boolean revocado(String jti) {
        return jti != null && revocados.containsKey(jti);
    }

    int cantidad() {
        return revocados.size();
    }

    private void limpiarVencidos() {
        Instant ahora = reloj.instant();
        revocados.values().removeIf(expira -> expira.isBefore(ahora));
    }
}
