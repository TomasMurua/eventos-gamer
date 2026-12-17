package com.duoc.seguridadcalidad.api.service;

import com.duoc.seguridadcalidad.api.dto.AvisoDto;
import com.duoc.seguridadcalidad.api.dto.PerfilRequest;
import com.duoc.seguridadcalidad.api.dto.UsuarioDto;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Avatares;
import com.duoc.seguridadcalidad.api.model.Comentario;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.ComentarioRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Perfil de cada usuario: nombre visible, juegos de interes, avatar y opciones de aviso. Los avisos se calculan al
 * entrar al perfil (no se envian correos): proximos eventos de sus juegos y comentarios nuevos en sus eventos.
 */
@Service
public class PerfilService {

    private static final Logger log = LoggerFactory.getLogger("seguridad");

    /** Maximo de avisos de cada tipo. */
    static final int AVISOS_POR_TIPO = 5;

    /** Los comentarios de los ultimos 30 dias cuentan como nuevos. */
    static final int DIAS_COMENTARIOS = 30;

    private final UsuarioRepository usuarios;
    private final EventoRepository eventos;
    private final ComentarioRepository comentarios;

    public PerfilService(UsuarioRepository usuarios, EventoRepository eventos, ComentarioRepository comentarios) {
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.comentarios = comentarios;
    }

    @Transactional(readOnly = true)
    public UsuarioDto perfil(String username) {
        return UsuarioDto.de(usuario(username));
    }

    /** Cambia los datos del perfil del usuario del token. El usuario, el correo y el rol no se tocan aqui. */
    @Transactional
    public UsuarioDto actualizar(String username, PerfilRequest r) {
        Usuario u = usuario(username);
        if (!Avatares.valido(r.avatar())) {
            throw new SolicitudInvalidaException("Elige uno de los avatares de la lista");
        }
        String nombre = r.nombre().trim().replaceAll("\\s+", " ");
        String juegos = normalizarJuegos(r.juegosInteres());
        u.actualizarPerfil(nombre, juegos, r.avatar(), r.notifEventos(), r.notifComentarios());
        log.info("Perfil actualizado: cuenta={}", username);
        return UsuarioDto.de(u);
    }

    /** Avisos del perfil segun las opciones que eligio el usuario. */
    @Transactional(readOnly = true)
    public List<AvisoDto> avisos(String username) {
        Usuario u = usuario(username);
        LocalDateTime ahora = LocalDateTime.now();
        List<AvisoDto> avisos = new ArrayList<>();
        List<String> juegos = juegos(u.getJuegosInteres());
        if (u.isNotifEventos() && !juegos.isEmpty()) {
            for (Evento e : eventos.proximosDeJuegos(ahora, juegos, PageRequest.of(0, AVISOS_POR_TIPO))) {
                avisos.add(new AvisoDto("EVENTO", "Próximo evento de " + e.getVideojuego(), e.getId(), e.getNombre(),
                        e.getFechaHora()));
            }
        }
        if (u.isNotifComentarios()) {
            List<Comentario> nuevos = comentarios.recientesEnEventosDe(u.getId(), ahora.minusDays(DIAS_COMENTARIOS),
                    PageRequest.of(0, AVISOS_POR_TIPO));
            for (Comentario c : nuevos) {
                avisos.add(new AvisoDto("COMENTARIO", "@" + c.getUsuario().getUsername() + " comentó tu evento",
                        c.getEvento().getId(), c.getEvento().getNombre(), c.getCreadoEn()));
            }
        }
        return avisos;
    }

    /** Juegos separados por coma, sin espacios repetidos ni duplicados. Vacio queda como null. */
    static String normalizarJuegos(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        List<String> lista = Arrays.stream(texto.split(","))
                .map(j -> j.trim().replaceAll("\\s+", " "))
                .filter(j -> !j.isEmpty())
                .distinct()
                .toList();
        return lista.isEmpty() ? null : String.join(", ", lista);
    }

    /** Juegos de interes en minusculas, para compararlos con el videojuego de cada evento. */
    static List<String> juegos(String texto) {
        if (texto == null || texto.isBlank()) {
            return List.of();
        }
        return Arrays.stream(texto.split(","))
                .map(j -> j.trim().toLowerCase(Locale.ROOT))
                .filter(j -> !j.isEmpty())
                .toList();
    }

    private Usuario usuario(String username) {
        return usuarios.findByUsername(username).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
