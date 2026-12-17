package com.duoc.seguridadcalidad.api.service;

import com.duoc.seguridadcalidad.api.dto.MarcaDto;
import com.duoc.seguridadcalidad.api.dto.MarcaRequest;
import com.duoc.seguridadcalidad.api.error.ConflictoException;
import com.duoc.seguridadcalidad.api.error.SolicitudInvalidaException;
import com.duoc.seguridadcalidad.api.model.Banner;
import com.duoc.seguridadcalidad.api.model.Evento;
import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.BannerRepository;
import com.duoc.seguridadcalidad.api.repository.EventoRepository;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Marcas de las cuentas de empresa. Cada empresa ve y cambia solo sus marcas: la marca de otra empresa responde 404,
 * igual que una que no existe, para no revelar cuales hay. Los textos salen en paginas publicas, asi que pasan por
 * el mismo filtro que los comentarios.
 */
@Service
public class EmpresaService {

    private static final Logger log = LoggerFactory.getLogger("seguridad");

    /** Maximo de marcas por empresa. */
    static final int MAX_MARCAS = 10;

    private final BannerRepository banners;
    private final EventoRepository eventos;
    private final UsuarioRepository usuarios;
    private final FiltroComentarios filtro;

    public EmpresaService(BannerRepository banners, EventoRepository eventos, UsuarioRepository usuarios,
                          FiltroComentarios filtro) {
        this.banners = banners;
        this.eventos = eventos;
        this.usuarios = usuarios;
        this.filtro = filtro;
    }

    @Transactional(readOnly = true)
    public List<MarcaDto> marcas(String username) {
        Usuario empresa = empresa(username);
        return banners.findByEmpresaIdOrderByIdAsc(empresa.getId()).stream().map(MarcaDto::de).toList();
    }

    @Transactional(readOnly = true)
    public MarcaDto marca(String username, Long id) {
        return MarcaDto.de(propia(empresa(username), id));
    }

    // READ COMMITTED: despues de esperar el bloqueo, el conteo ve lo que otra transaccion ya guardo
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public MarcaDto crear(String username, MarcaRequest r) {
        Usuario empresa = empresa(username);
        // Bloquea la fila de la empresa: dos altas simultaneas no pueden saltarse el maximo de marcas
        usuarios.bloquear(empresa.getId());
        if (banners.countByEmpresaId(empresa.getId()) >= MAX_MARCAS) {
            throw new ConflictoException("Llegaste al máximo de " + MAX_MARCAS + " marcas por empresa");
        }
        Banner nueva = new Banner(empresa, LocalDateTime.now());
        aplicar(nueva, r);
        Banner guardada = banners.save(nueva);
        log.info("Marca creada: empresa={} marca={}", username, guardada.getId());
        return MarcaDto.de(guardada);
    }

    @Transactional
    public MarcaDto actualizar(String username, Long id, MarcaRequest r) {
        Banner marca = propia(empresa(username), id);
        aplicar(marca, r);
        log.info("Marca modificada: empresa={} marca={}", username, id);
        return MarcaDto.de(marca);
    }

    @Transactional
    public void eliminar(String username, Long id) {
        Banner marca = propia(empresa(username), id);
        banners.delete(marca);
        log.info("Marca eliminada: empresa={} marca={}", username, id);
    }

    private void aplicar(Banner marca, MarcaRequest r) {
        String nombre = Textos.limpiar(r.marca());
        String mensaje = Textos.limpiar(r.mensaje());
        String rubro = Textos.limpiar(r.rubro());
        if (nombre == null || mensaje == null || rubro == null) {
            throw new SolicitudInvalidaException("Completa la marca, el mensaje y el rubro");
        }
        for (String texto : List.of(nombre, mensaje, rubro)) {
            if (filtro.revisar(texto).isPresent()) {
                throw new SolicitudInvalidaException("El texto de la marca no cumple las normas del sitio");
            }
        }
        if (r.activo() && !r.enInicio() && !r.enBusqueda() && !r.enEventos()
                && (r.eventos() == null || r.eventos().isEmpty())) {
            throw new SolicitudInvalidaException("Elige al menos una sección o un evento donde mostrar la marca");
        }
        marca.actualizar(nombre, mensaje, rubro, r.activo(), r.enInicio(), r.enBusqueda(), r.enEventos(),
                eventosElegidos(r.eventos(), marca.getEventos()));
    }

    /**
     * Los eventos tienen que existir y no haber ocurrido todavia. Los que la marca ya tenia se pueden conservar aunque
     * hayan pasado, para que editar otro dato no los quite. Los ids repetidos se cuentan una vez.
     */
    private Set<Evento> eventosElegidos(List<Long> ids, Set<Evento> actuales) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        Set<Long> unicos = new LinkedHashSet<>(ids);
        List<Evento> encontrados = eventos.findAllById(unicos);
        if (encontrados.size() != unicos.size()) {
            throw new SolicitudInvalidaException("Alguno de los eventos elegidos no existe");
        }
        LocalDateTime ahora = LocalDateTime.now();
        Set<Long> yaElegidos = actuales.stream().map(Evento::getId).collect(Collectors.toSet());
        for (Evento e : encontrados) {
            if (e.getFechaHora().isBefore(ahora) && !yaElegidos.contains(e.getId())) {
                throw new SolicitudInvalidaException("Solo puedes elegir eventos que todavía no ocurren");
            }
        }
        return new LinkedHashSet<>(encontrados);
    }

    private Banner propia(Usuario empresa, Long id) {
        return banners.findByIdAndEmpresaId(id, empresa.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** Ademas de la regla de Spring Security por ruta, se revisa el rol en la base de datos. */
    private Usuario empresa(String username) {
        Usuario u = usuarios.findByUsername(username).orElseThrow(() -> new AccessDeniedException("sin usuario"));
        if (!u.esEmpresa()) {
            throw new AccessDeniedException("no es empresa");
        }
        return u;
    }
}
