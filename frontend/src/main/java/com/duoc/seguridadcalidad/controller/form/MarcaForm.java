package com.duoc.seguridadcalidad.controller.form;

import com.duoc.seguridadcalidad.backend.Dtos.Marca;
import com.duoc.seguridadcalidad.backend.Dtos.MarcaEvento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Formulario de una marca de empresa: textos del aviso, secciones del sitio y eventos donde estara presente. */
public class MarcaForm {

    @NotBlank(message = "Escribe el nombre de la marca")
    @Size(max = 60, message = "Hasta 60 caracteres")
    private String marca;

    @NotBlank(message = "Escribe el mensaje del aviso")
    @Size(max = 160, message = "Hasta 160 caracteres")
    private String mensaje;

    @NotBlank(message = "Indica el rubro")
    @Size(max = 40, message = "Hasta 40 caracteres")
    private String rubro;

    private boolean activo = true;

    private boolean enInicio = true;

    private boolean enBusqueda;

    private boolean enEventos;

    @Size(max = 20, message = "Elige hasta 20 eventos")
    private List<Long> eventos = new ArrayList<>();

    /** Formulario con los datos actuales de la marca. */
    public static MarcaForm de(Marca m) {
        MarcaForm f = new MarcaForm();
        f.marca = m.marca();
        f.mensaje = m.mensaje();
        f.rubro = m.rubro();
        f.activo = m.activo();
        f.enInicio = m.enInicio();
        f.enBusqueda = m.enBusqueda();
        f.enEventos = m.enEventos();
        f.eventos = new ArrayList<>(m.eventos().stream().map(MarcaEvento::id).toList());
        return f;
    }

    /** Una marca activa tiene que salir en alguna parte: una seccion o un evento. */
    public boolean sinUbicacion() {
        return activo && !enInicio && !enBusqueda && !enEventos && (eventos == null || eventos.isEmpty());
    }

    public Map<String, Object> paraApi() {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("marca", marca);
        datos.put("mensaje", mensaje);
        datos.put("rubro", rubro);
        datos.put("activo", activo);
        datos.put("enInicio", enInicio);
        datos.put("enBusqueda", enBusqueda);
        datos.put("enEventos", enEventos);
        datos.put("eventos", eventos == null ? List.of() : eventos);
        return datos;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getRubro() {
        return rubro;
    }

    public void setRubro(String rubro) {
        this.rubro = rubro;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public boolean isEnInicio() {
        return enInicio;
    }

    public void setEnInicio(boolean enInicio) {
        this.enInicio = enInicio;
    }

    public boolean isEnBusqueda() {
        return enBusqueda;
    }

    public void setEnBusqueda(boolean enBusqueda) {
        this.enBusqueda = enBusqueda;
    }

    public boolean isEnEventos() {
        return enEventos;
    }

    public void setEnEventos(boolean enEventos) {
        this.enEventos = enEventos;
    }

    public List<Long> getEventos() {
        return eventos;
    }

    public void setEventos(List<Long> eventos) {
        this.eventos = eventos;
    }
}
