package com.duoc.seguridadcalidad.backend;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Estructuras que devuelve la API del backend. */
public final class Dtos {

    private Dtos() {
    }

    public record LoginResponse(String token, String tipo, long expiraEnSegundos, String username, String nombre,
                                String rol) {
    }

    public record EventoResumen(Long id, String nombre, String videojuego, String categoria, String modalidad,
                                String pais, String ciudad, LocalDateTime fechaHora, String resumen, int popularidad,
                                boolean destacado, String portada) {

        public String lugar() {
            return ciudad == null ? pais : ciudad + ", " + pais;
        }

        public boolean online() {
            return "ONLINE".equals(modalidad);
        }
    }

    public record Foto(String url, String descripcion) {
    }

    public record EventoDetalle(Long id, String nombre, String videojuego, String categoria, String modalidad,
                                String pais, String ciudad, LocalDateTime fechaHora, String ubicacion,
                                String enlaceAcceso, String organizador, String descripcion, String requisitos,
                                String inscripcion, Integer cupos, int popularidad, List<Foto> fotos,
                                String autor, boolean editable, List<Medio> medios, Comunidad comunidad,
                                Servicios servicios, List<String> expositores, List<Banner> marcasPresentes,
                                List<Banner> publicidad) {

        public boolean online() {
            return "ONLINE".equals(modalidad);
        }

        /** Nombres de los servicios disponibles, en el orden en que se muestran. */
        public List<String> serviciosDisponibles() {
            return servicios == null ? List.of() : servicios.disponibles();
        }
    }

    /** Servicios disponibles para quienes asisten a un evento. */
    public record Servicios(boolean estacionamiento, boolean locomocion, boolean comida, boolean alojamiento) {

        public List<String> disponibles() {
            List<String> lista = new ArrayList<>();
            if (estacionamiento) {
                lista.add("Estacionamiento");
            }
            if (locomocion) {
                lista.add("Locomoción colectiva para llegar");
            }
            if (comida) {
                lista.add("Servicio de comidas");
            }
            if (alojamiento) {
                lista.add("Alojamiento cercano");
            }
            return lista;
        }
    }

    /** Foto o video que subio el autor del evento. */
    public record Medio(Long id, String tipo, String descripcion) {

        public boolean video() {
            return "VIDEO".equals(tipo);
        }
    }

    /**
     * Comentario del detalle. estado es PUBLICADO o PENDIENTE (un comentario propio que espera revision);
     * denunciable indica si el usuario que mira la pagina lo puede denunciar.
     */
    public record Comentario(Long id, String usuario, String texto, LocalDateTime fecha, boolean eliminable,
                             String estado, boolean denunciable) {

        public boolean enRevision() {
            return "PENDIENTE".equals(estado);
        }
    }

    public record Comunidad(Double promedio, int totalValoraciones, Integer miValoracion, List<Comentario> comentarios,
                            long compartidos) {
    }

    /** Publicacion del muro de la comunidad. */
    public record Compartido(Long eventoId, String evento, String usuario, String mensaje, LocalDateTime fecha) {
    }

    public record RegistroResponse(String username, String nombre) {
    }

    /** Respuesta de error de la API: mensaje general y, si hay, el mensaje de cada campo. */
    public record ErrorApi(int status, String mensaje, java.util.Map<String, String> errores) {
    }

    public record Banner(String marca, String mensaje, String rubro) {
    }

    public record Portada(List<EventoResumen> recientes, List<EventoResumen> populares,
                          List<EventoResumen> destacados, List<Banner> banners, List<Compartido> compartidos,
                          List<EventoResumen> proximos) {
    }

    public record Filtros(List<String> videojuegos, List<String> categorias, List<String> paises,
                          List<String> ciudades, List<String> categoriasPublicables) {
    }

    public record Usuario(String username, String email, String nombre, String rol, String juegosInteres,
                          String avatar, boolean notifEventos, boolean notifComentarios) {

        public String rolVisible() {
            return switch (rol == null ? "" : rol) {
                case "ADMIN" -> "Administrador";
                case "EMPRESA" -> "Empresa";
                default -> "Usuario";
            };
        }
    }

    /** Aviso del perfil: un evento proximo de un juego de interes (EVENTO) o un comentario nuevo (COMENTARIO). */
    public record Aviso(String tipo, String texto, Long eventoId, String evento, LocalDateTime fecha) {
    }

    /** Marca de una cuenta de empresa, con sus secciones y eventos. */
    public record Marca(Long id, String marca, String mensaje, String rubro, boolean activo, boolean enInicio,
                       boolean enBusqueda, boolean enEventos, List<MarcaEvento> eventos) {

        /** Secciones elegidas, para mostrarlas en el listado. */
        public List<String> secciones() {
            List<String> lista = new ArrayList<>();
            if (enInicio) {
                lista.add("Inicio");
            }
            if (enBusqueda) {
                lista.add("Búsqueda");
            }
            if (enEventos) {
                lista.add("Páginas de eventos");
            }
            return lista;
        }
    }

    /** Evento elegido por una marca. */
    public record MarcaEvento(Long id, String nombre, LocalDateTime fechaHora) {
    }

    /** Cuenta vista desde el panel de administracion. {@code version} cambia con cada edicion y evita pisar cambios ajenos. */
    public record UsuarioAdmin(Long id, String username, String email, String nombre, String rol, boolean activo,
                               LocalDateTime creadoEn, long version) {

        public boolean admin() {
            return "ADMIN".equals(rol);
        }

        public boolean empresa() {
            return "EMPRESA".equals(rol);
        }
    }

    /** Resultado de denunciar un comentario. */
    public record DenunciaRespuesta(boolean comentarioOculto) {
    }

    /** Comentario en la cola de moderacion, con sus denuncias por motivo. */
    public record ComentarioModeracion(Long id, Long eventoId, String evento, String autor, String texto,
                                       LocalDateTime fecha, String estado, String motivoRevision,
                                       java.util.Map<String, Long> denuncias, long totalDenuncias, String moderadoPor,
                                       LocalDateTime moderadoEn) {
    }

    /** Una vista de la moderacion y el total de cada vista. */
    public record ColaModeracion(String vista, long pendientes, long denunciados, long rechazados,
                                 List<ComentarioModeracion> comentarios) {
    }
}
