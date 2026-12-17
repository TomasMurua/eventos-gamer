package com.duoc.seguridadcalidad.api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.duoc.seguridadcalidad.api.model.Usuario;
import com.duoc.seguridadcalidad.api.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UsuariosInicialesTest {

    @Mock
    UsuarioRepository usuarios;

    @Mock
    PasswordEncoder encoder;

    static Usuario usuario(String username, String rol) {
        return new Usuario(username, username + "@eventosgamer.cl", username, "hash-del-script", rol);
    }

    @Test
    void sinVariablesDeEntornoNoCambiaNada() {
        new UsuariosIniciales(usuarios, encoder, "", "", "").run(null);
        verify(usuarios, never()).findByUsername(any());
        verify(encoder, never()).encode(any());
    }

    @Test
    void aplicaLasClavesDelEntornoYCreaALlam() {
        Usuario ana = usuario("ana", "USER");
        Usuario diego = usuario("diego", "USER");
        Usuario admin = usuario("admin", "ADMIN");
        Usuario neonbyte = usuario("neonbyte", "EMPRESA");
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(usuarios.findByUsername("diego")).thenReturn(Optional.of(diego));
        when(usuarios.findByUsername("neonbyte")).thenReturn(Optional.of(neonbyte));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findByUsername("llam")).thenReturn(Optional.empty());
        when(usuarios.save(any())).thenAnswer(i -> i.getArgument(0));
        when(encoder.encode(any())).thenAnswer(i -> "bcrypt:" + i.getArgument(0));

        new UsuariosIniciales(usuarios, encoder, "ClaveUsuario1", "ClaveAdmin1", "ClaveLlam1").run(null);

        assertThat(ana.getPasswordHash()).isEqualTo("bcrypt:ClaveUsuario1");
        assertThat(diego.getPasswordHash()).isEqualTo("bcrypt:ClaveUsuario1");
        assertThat(neonbyte.getPasswordHash()).isEqualTo("bcrypt:ClaveUsuario1");
        assertThat(admin.getPasswordHash()).isEqualTo("bcrypt:ClaveAdmin1");
        verify(usuarios).save(org.mockito.ArgumentMatchers.argThat(u -> u.getUsername().equals("llam") && u.esAdmin()));
    }

    @Test
    void llamExistenteSoloCambiaSuClave() {
        Usuario llam = usuario("llam", "ADMIN");
        when(usuarios.findByUsername("llam")).thenReturn(Optional.of(llam));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.empty());
        when(encoder.encode("ClaveLlam1")).thenReturn("nuevo");

        new UsuariosIniciales(usuarios, encoder, "", "ClaveAdmin1", "ClaveLlam1").run(null);

        assertThat(llam.getPasswordHash()).isEqualTo("nuevo");
        verify(usuarios, never()).save(any());
    }

    @Test
    void noDeshaceUnaClaveCambiadaDesdeElPanel() {
        Usuario admin = usuario("admin", "ADMIN");
        Usuario llam = usuario("llam", "ADMIN");
        // Un administrador les asigno otra clave porque la del entorno se filtro
        admin.cambiarClave("hash-del-panel", LocalDateTime.now(ZoneOffset.UTC));
        llam.cambiarClave("hash-del-panel-llam", LocalDateTime.now(ZoneOffset.UTC));
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(usuarios.findByUsername("llam")).thenReturn(Optional.of(llam));

        new UsuariosIniciales(usuarios, encoder, "", "ClaveAdmin1", "ClaveLlam1").run(null);

        assertThat(admin.getPasswordHash()).isEqualTo("hash-del-panel");
        assertThat(llam.getPasswordHash()).isEqualTo("hash-del-panel-llam");
        verify(encoder, never()).encode(any());
    }

    @Test
    void noRecodificaUnaClaveQueYaEsLaDelEntorno() {
        Usuario admin = new Usuario("admin", "admin@eventosgamer.cl", "Admin", "hash-actual", "ADMIN");
        when(usuarios.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(encoder.matches("ClaveAdmin1", "hash-actual")).thenReturn(true);

        new UsuariosIniciales(usuarios, encoder, "", "ClaveAdmin1", "").run(null);

        assertThat(admin.getPasswordHash()).isEqualTo("hash-actual");
        verify(encoder, never()).encode(any());
    }
}
