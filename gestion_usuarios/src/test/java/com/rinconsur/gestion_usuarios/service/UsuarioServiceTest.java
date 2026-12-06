package com.rinconsur.gestion_usuarios.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import com.rinconsur.gestion_usuarios.client.NotificacionesClient;
import com.rinconsur.gestion_usuarios.model.Usuario;
import com.rinconsur.gestion_usuarios.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("Test Unitario de UsuarioService")
public class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRep;

    @Mock
    private NotificacionesClient notificacionesClient;

    @Mock
    private FotoService fotoService;

    private static final String HASH_CLAVE = new BCryptPasswordEncoder(4).encode("Clave123!");

    @Spy
    private ValidadorSeguridadClave validadorClave = new ValidadorSeguridadClave();

    @Spy
    private BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @InjectMocks
    private UsuarioService service;

    private Usuario usuario(Long id, String correo, String rol, boolean activo) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Ana Perez");
        u.setCorreo(correo);
        u.setRut("12345678-9");
        u.setPerfil("P-01");
        u.setRol(rol);
        u.setActivo(activo);
        u.setPasswordHash(HASH_CLAVE);
        return u;
    }

    @Test
    @DisplayName("Listar retorna todos los usuarios")
    void listar_retornaUsuarios() {
        when(usuarioRep.findAll()).thenReturn(List.of(usuario(1L, "a@gmail.com", "ADMIN", true)));

        assertEquals(1, service.listar().size());
    }

    @Test
    @DisplayName("Buscar por correo existente retorna el usuario")
    void buscarPorCorreo_existente() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        assertSame(u, service.buscarPorCorreo("a@gmail.com"));
    }

    @Test
    @DisplayName("Buscar por correo inexistente lanza error")
    void buscarPorCorreo_inexistente() {
        when(usuarioRep.findByCorreoIgnoreCase("x@gmail.com")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.buscarPorCorreo("x@gmail.com"));

        assertEquals("Usuario no encontrado.", ex.getMessage());
    }

    @Test
    @DisplayName("Login con datos correctos retorna el usuario")
    void login_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        assertSame(u, service.login("a@gmail.com", "Clave123!"));
    }

    @Test
    @DisplayName("Login con clave incorrecta lanza error")
    void login_claveIncorrecta() {
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com"))
                .thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.login("a@gmail.com", "Otra123!"));

        assertEquals("Contraseña incorrecta.", ex.getMessage());
    }

    @Test
    @DisplayName("Login con cuenta deshabilitada lanza error de estado")
    void login_cuentaDeshabilitada() {
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com"))
                .thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", false)));

        assertThrows(IllegalStateException.class, () -> service.login("a@gmail.com", "Clave123!"));
    }

    @Test
    @DisplayName("Login con correo no registrado lanza error")
    void login_correoNoRegistrado() {
        when(usuarioRep.findByCorreoIgnoreCase("x@gmail.com")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.login("x@gmail.com", "Clave123!"));

        assertEquals("Este correo no está registrado.", ex.getMessage());
    }

    @Test
    @DisplayName("Crear colaborador con RUT inválido lanza error")
    void crearColaborador_rutInvalido() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal("Ana Perez", "a@gmail.com", "123", "P-01", "OBSERVADOR"));

        assertEquals("El RUT debe tener el formato 12345678-9.", ex.getMessage());
    }

    @Test
    @DisplayName("Crear colaborador con correo repetido lanza error")
    void crearColaborador_correoRepetido() {
        when(usuarioRep.existsByCorreoIgnoreCase("a@gmail.com")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal("Ana Perez", "a@gmail.com", "12345678-9", "P-01", "OBSERVADOR"));

        assertEquals("Este correo ya está registrado.", ex.getMessage());
    }

    @Test
    @DisplayName("Crear colaborador guarda y envía la clave por correo")
    void crearColaborador_correcto() {
        when(usuarioRep.existsByCorreoIgnoreCase("A@gmail.com")).thenReturn(false);
        when(usuarioRep.existsByRutIgnoreCase("12345678-9")).thenReturn(false);
        when(usuarioRep.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });
        when(notificacionesClient.enviarCorreo(any(), any(), any(), any(), any())).thenReturn(true);

        Map<String, Object> r = service.crearColaboradorConClaveTemporal(
                "Ana Perez", "A@gmail.com", "12345678-9", "P-01", "OBSERVADOR");

        assertEquals(5L, r.get("id"));
        assertEquals("a@gmail.com", r.get("correo"));
    }

    @Test
    @DisplayName("Si falla el correo, el colaborador se elimina y se informa")
    void crearColaborador_fallaCorreo() {
        when(usuarioRep.existsByCorreoIgnoreCase("a@gmail.com")).thenReturn(false);
        when(usuarioRep.existsByRutIgnoreCase("12345678-9")).thenReturn(false);
        when(usuarioRep.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(notificacionesClient.enviarCorreo(any(), any(), any(), any(), any())).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.crearColaboradorConClaveTemporal(
                "Ana Perez", "a@gmail.com", "12345678-9", "P-01", "OBSERVADOR"));

        verify(usuarioRep).delete(any(Usuario.class));
    }

    @Test
    @DisplayName("Generar clave temporal por alguien que no es admin lanza error")
    void generarClaveTemporal_noAdmin() {
        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "OBSERVADOR", true)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.generarClaveTemporal(2L, 1L));

        assertEquals("Solo un administrador puede generar claves temporales.", ex.getMessage());
    }

    @Test
    @DisplayName("Generar clave temporal para uno mismo lanza error")
    void generarClaveTemporal_mismaCuenta() {
        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));

        assertThrows(IllegalArgumentException.class, () -> service.generarClaveTemporal(1L, 1L));
    }

    @Test
    @DisplayName("Generar clave temporal correcta envía correo y guarda")
    void generarClaveTemporal_correcto() {
        Usuario objetivo = usuario(2L, "b@gmail.com", "OBSERVADOR", true);
        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));
        when(usuarioRep.findById(2L)).thenReturn(Optional.of(objetivo));
        when(notificacionesClient.enviarCorreo(any(), any(), any(), any(), any())).thenReturn(true);

        Map<String, Object> r = service.generarClaveTemporal(2L, 1L);

        assertEquals("b@gmail.com", r.get("correo"));
        assertTrue(objetivo.isDebeCambiarClave());
        verify(usuarioRep).save(objetivo);
        verify(notificacionesClient).resolverSolicitudClave("b@gmail.com");
    }

    @Test
    @DisplayName("Cambiar clave con una nueva clave débil lanza error")
    void cambiarClave_claveDebil() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiarClave("a@gmail.com", "Clave123!", "abc", false));

        assertEquals("La contraseña debe tener al menos 8 caracteres.", ex.getMessage());
    }

    @Test
    @DisplayName("Cambiar clave con clave actual incorrecta lanza error")
    void cambiarClave_actualIncorrecta() {
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com"))
                .thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiarClave("a@gmail.com", "Mala123!", "Nueva123!", false));

        assertEquals("La contraseña actual no es correcta.", ex.getMessage());
    }

    @Test
    @DisplayName("Cambiar clave con la misma clave lanza error")
    void cambiarClave_igualALaActual() {
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com"))
                .thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiarClave("a@gmail.com", "Clave123!", "Clave123!", false));

        assertEquals("La nueva contraseña debe ser diferente a la actual.", ex.getMessage());
    }

    @Test
    @DisplayName("Cambiar clave correcta guarda y quita el cambio obligatorio")
    void cambiarClave_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setDebeCambiarClave(true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        service.cambiarClave("a@gmail.com", "Clave123!", "Nueva123!", false);

        assertFalse(u.isDebeCambiarClave());
        assertTrue(encoder.matches("Nueva123!", u.getPasswordHash()));
        verify(usuarioRep).save(u);
    }

    @Test
    @DisplayName("No puedes deshabilitar tu propia cuenta")
    void cambiarEstado_propiaCuenta() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiarEstadoActivo(1L, 1L, false));

        assertEquals("No puedes deshabilitar tu propia cuenta.", ex.getMessage());
    }

    @Test
    @DisplayName("No se puede deshabilitar al último admin activo")
    void cambiarEstado_ultimoAdmin() {
        when(usuarioRep.findById(2L)).thenReturn(Optional.of(usuario(2L, "b@gmail.com", "ADMIN", true)));
        when(usuarioRep.countByRolIgnoreCaseAndActivoTrue("ADMIN")).thenReturn(1L);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiarEstadoActivo(2L, 1L, false));

        assertEquals("Debe quedar al menos un administrador activo.", ex.getMessage());
    }

    @Test
    @DisplayName("Deshabilitar a un observador guarda activo en false")
    void cambiarEstado_correcto() {
        Usuario u = usuario(2L, "b@gmail.com", "OBSERVADOR", true);
        when(usuarioRep.findById(2L)).thenReturn(Optional.of(u));
        when(usuarioRep.save(u)).thenReturn(u);

        Usuario r = service.cambiarEstadoActivo(2L, 1L, false);

        assertFalse(r.isActivo());
    }

    @Test
    @DisplayName("No puedes cambiar tu propio perfil")
    void cambiarPerfil_propioPerfil() {
        assertThrows(IllegalArgumentException.class, () -> service.cambiarPerfil(1L, 1L, "P-02", "SUPERVISOR"));
    }

    @Test
    @DisplayName("Cambiar perfil con valor inválido lanza error")
    void cambiarPerfil_perfilInvalido() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.cambiarPerfil(2L, 1L, "P-99", "SUPERVISOR"));

        assertEquals("El perfil debe ser P-01, P-02, P-03 o P-04.", ex.getMessage());
    }

    @Test
    @DisplayName("Cambiar perfil correcto guarda perfil y rol")
    void cambiarPerfil_correcto() {
        Usuario u = usuario(2L, "b@gmail.com", "OBSERVADOR", true);
        when(usuarioRep.findById(2L)).thenReturn(Optional.of(u));
        when(usuarioRep.save(u)).thenReturn(u);

        Usuario r = service.cambiarPerfil(2L, 1L, "P-02", "SUPERVISOR");

        assertEquals("P-02", r.getPerfil());
        assertEquals("SUPERVISOR", r.getRol());
    }

    @Test
    @DisplayName("Solo puedes editar tus propios datos")
    void actualizarDatos_otroUsuario() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.actualizarDatos(2L, 1L, "Ana", "a@gmail.com"));

        assertEquals("Solo puedes modificar tus propios datos desde tu perfil.", ex.getMessage());
    }

    @Test
    @DisplayName("Actualizar datos con nombre vacío lanza error")
    void actualizarDatos_nombreVacio() {
        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.actualizarDatos(1L, 1L, " ", "a@gmail.com"));

        assertEquals("El nombre es obligatorio.", ex.getMessage());
    }

    @Test
    @DisplayName("Actualizar datos con correo de otro usuario lanza error")
    void actualizarDatos_correoDeOtro() {
        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));
        when(usuarioRep.findByCorreoIgnoreCase("b@gmail.com"))
                .thenReturn(Optional.of(usuario(2L, "b@gmail.com", "OBSERVADOR", true)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.actualizarDatos(1L, 1L, "Ana", "b@gmail.com"));

        assertEquals("Este correo ya está registrado por otro usuario.", ex.getMessage());
    }

    @Test
    @DisplayName("Actualizar datos correcto guarda nombre y correo")
    void actualizarDatos_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        when(usuarioRep.findById(1L)).thenReturn(Optional.of(u));
        when(usuarioRep.findByCorreoIgnoreCase("nuevo@gmail.com")).thenReturn(Optional.empty());
        when(usuarioRep.save(u)).thenReturn(u);

        Usuario r = service.actualizarDatos(1L, 1L, " Ana Maria ", "Nuevo@gmail.com");

        assertEquals("Ana Maria", r.getNombre());
        assertEquals("nuevo@gmail.com", r.getCorreo());
    }

    @Test
    @DisplayName("Actualizar perfil propio guarda la descripción sin espacios")
    void actualizarPerfilPropio_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));
        when(usuarioRep.save(u)).thenReturn(u);

        Usuario r = service.actualizarPerfilPropio("a@gmail.com", "  Hola  ");

        assertEquals("Hola", r.getDescripcion());
    }

    @Test
    @DisplayName("Subir foto guarda la URL y elimina la anterior")
    void subirFoto_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setFotoUrl("/api/usuarios/fotos/vieja.png");
        MultipartFile archivo = org.mockito.Mockito.mock(MultipartFile.class);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));
        when(fotoService.guardar(1L, archivo)).thenReturn("/api/usuarios/fotos/nueva.png");
        when(usuarioRep.save(u)).thenReturn(u);

        Usuario r = service.subirFoto("a@gmail.com", archivo);

        assertEquals("/api/usuarios/fotos/nueva.png", r.getFotoUrl());
        verify(fotoService).reemplazar("/api/usuarios/fotos/vieja.png");
    }

    @Test
    @DisplayName("Recuperación con correo desconocido responde igual y no envía nada")
    void recuperacion_correoDesconocido() {
        when(usuarioRep.findByCorreoIgnoreCase("x@gmail.com")).thenReturn(Optional.empty());

        Map<String, String> r = service.solicitarRecuperacionNeutral("x@gmail.com");

        assertTrue(r.get("mensaje").startsWith("Si el correo se encuentra registrado"));
        verify(notificacionesClient, never()).enviarCorreo(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Recuperación con correo activo guarda código y envía correo")
    void recuperacion_correoActivo() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        service.solicitarRecuperacionNeutral("a@gmail.com");

        assertEquals(6, u.getCodigoRecuperacion().length());
        verify(usuarioRep).save(u);
        verify(notificacionesClient).enviarCorreo(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Verificar código vencido lanza error")
    void verificarCodigo_vencido() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setCodigoRecuperacion("123456");
        u.setCodigoExpiracionMs(System.currentTimeMillis() - 1000);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.verificarCodigoRecuperacion("a@gmail.com", "123456"));

        assertEquals("El código ha vencido (más de 5 minutos). Solicita uno nuevo.", ex.getMessage());
    }

    @Test
    @DisplayName("Verificar código incorrecto suma un intento")
    void verificarCodigo_incorrecto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setCodigoRecuperacion("123456");
        u.setCodigoExpiracionMs(System.currentTimeMillis() + 60000);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.verificarCodigoRecuperacion("a@gmail.com", "000000"));

        assertEquals("Código incorrecto. Intentos restantes: 2", ex.getMessage());
        assertEquals(1, u.getIntentosRecuperacion());
    }

    @Test
    @DisplayName("Verificar código correcto no lanza error")
    void verificarCodigo_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setCodigoRecuperacion("123456");
        u.setCodigoExpiracionMs(System.currentTimeMillis() + 60000);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        assertDoesNotThrow(() -> service.verificarCodigoRecuperacion("a@gmail.com", "123456"));
    }

    @Test
    @DisplayName("Confirmar recuperación cambia la clave y limpia el código")
    void confirmarRecuperacion_correcto() {
        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setCodigoRecuperacion("123456");
        u.setCodigoExpiracionMs(System.currentTimeMillis() + 60000);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        service.confirmarRecuperacion("a@gmail.com", "123456", "Nueva123!");

        assertNull(u.getCodigoRecuperacion());
        assertTrue(encoder.matches("Nueva123!", u.getPasswordHash()));
        verify(usuarioRep).save(u);
    }

    @Test
    @DisplayName("Limpiar códigos vencidos borra solo los vencidos")
    void limpiarCodigosVencidos_borraVencidos() {
        Usuario vencido = usuario(1L, "a@gmail.com", "ADMIN", true);
        vencido.setCodigoRecuperacion("111111");
        vencido.setCodigoExpiracionMs(System.currentTimeMillis() - 1000);
        Usuario vigente = usuario(2L, "b@gmail.com", "ADMIN", true);
        vigente.setCodigoRecuperacion("222222");
        vigente.setCodigoExpiracionMs(System.currentTimeMillis() + 60000);
        when(usuarioRep.findAll()).thenReturn(List.of(vencido, vigente));

        service.limpiarCodigosVencidos();

        assertNull(vencido.getCodigoRecuperacion());
        assertEquals("222222", vigente.getCodigoRecuperacion());
    }

    @Test
    @DisplayName("Crear colaborador valida nombre, correo, perfil, rol y RUT duplicado")
    void crearColaborador_validacionesCompletas() {
        assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal(" ", "a@gmail.com", "12345678-9", "P-01", "OBSERVADOR"));
        assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal("Ana", "mal_correo", "12345678-9", "P-01", "OBSERVADOR"));
        assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal("Ana", "a@gmail.com", "12345678-9", "P-99", "OBSERVADOR"));
        assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal("Ana", "a@gmail.com", "12345678-9", "P-01", "INVENTADO"));

        when(usuarioRep.existsByCorreoIgnoreCase("a@gmail.com")).thenReturn(false);
        when(usuarioRep.existsByRutIgnoreCase("12345678-9")).thenReturn(true);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.crearColaboradorConClaveTemporal("Ana", "a@gmail.com", "12345678-9", "P-01", "OBSERVADOR"));
        assertEquals("Este RUT ya está registrado.", ex.getMessage());
    }

    @Test
    @DisplayName("Generar clave temporal valida existencia, estado activo y fallo de correo")
    void generarClaveTemporal_validacionesExtras() {
        when(usuarioRep.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.generarClaveTemporal(2L, 99L));

        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));
        assertThrows(IllegalArgumentException.class, () -> service.generarClaveTemporal(99L, 1L));

        Usuario inactivo = usuario(2L, "b@gmail.com", "OBSERVADOR", false);
        when(usuarioRep.findById(2L)).thenReturn(Optional.of(inactivo));
        assertThrows(IllegalArgumentException.class, () -> service.generarClaveTemporal(2L, 1L));

        Usuario activo = usuario(3L, "c@gmail.com", "OBSERVADOR", true);
        when(usuarioRep.findById(3L)).thenReturn(Optional.of(activo));
        when(notificacionesClient.enviarCorreo(any(), any(), any(), any(), any())).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.generarClaveTemporal(3L, 1L));
    }

    @Test
    @DisplayName("Primer inicio de sesión permite cambiar clave sin clave actual y validar usuario inexistente")
    void cambiarClave_primerInicioYUsuarioInexistente() {
        when(usuarioRep.findByCorreoIgnoreCase("x@gmail.com")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.cambiarClave("x@gmail.com", null, "Nueva123!", true));

        Usuario u = usuario(1L, "a@gmail.com", "ADMIN", true);
        u.setDebeCambiarClave(true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(u));

        service.cambiarClave("a@gmail.com", null, "Nueva123!", true);
        assertFalse(u.isDebeCambiarClave());
    }

    @Test
    @DisplayName("Cambiar perfil valida rol inválido, usuario inexistente y último admin activo")
    void cambiarPerfil_validacionesExtras() {
        assertThrows(IllegalArgumentException.class, () -> service.cambiarPerfil(2L, 1L, "P-02", "ROL_MALO"));

        when(usuarioRep.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.cambiarPerfil(99L, 1L, "P-02", "SUPERVISOR"));

        when(usuarioRep.findById(2L)).thenReturn(Optional.of(usuario(2L, "b@gmail.com", "ADMIN", true)));
        when(usuarioRep.countByRolIgnoreCaseAndActivoTrue("ADMIN")).thenReturn(1L);
        assertThrows(IllegalArgumentException.class, () -> service.cambiarPerfil(2L, 1L, "P-02", "SUPERVISOR"));
    }

    @Test
    @DisplayName("Actualizar datos valida usuario inexistente y formato de correo")
    void actualizarDatos_validacionesExtras() {
        when(usuarioRep.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.actualizarDatos(99L, 99L, "Ana", "a@gmail.com"));

        when(usuarioRep.findById(1L)).thenReturn(Optional.of(usuario(1L, "a@gmail.com", "ADMIN", true)));
        assertThrows(IllegalArgumentException.class, () -> service.actualizarDatos(1L, 1L, "Ana", "correo_invalido"));
    }

    @Test
    @DisplayName("Recuperación cubre cuenta inactiva, código sin solicitar, intentos agotados y clave débil")
    void recuperacion_casosBorde() {
        Usuario inactivo = usuario(2L, "inactivo@gmail.com", "OBSERVADOR", false);
        when(usuarioRep.findByCorreoIgnoreCase("inactivo@gmail.com")).thenReturn(Optional.of(inactivo));
        service.solicitarRecuperacionNeutral("inactivo@gmail.com");
        assertNull(inactivo.getCodigoRecuperacion());

        Usuario sinCodigo = usuario(1L, "a@gmail.com", "ADMIN", true);
        when(usuarioRep.findByCorreoIgnoreCase("a@gmail.com")).thenReturn(Optional.of(sinCodigo));
        assertThrows(IllegalArgumentException.class, () -> service.verificarCodigoRecuperacion("a@gmail.com", "123456"));

        sinCodigo.setCodigoRecuperacion("123456");
        sinCodigo.setCodigoExpiracionMs(System.currentTimeMillis() + 60000);
        sinCodigo.setIntentosRecuperacion(2);
        IllegalArgumentException ultimoIntento = assertThrows(IllegalArgumentException.class,
                () -> service.verificarCodigoRecuperacion("a@gmail.com", "000000"));
        assertTrue(ultimoIntento.getMessage().contains("Ya no quedan intentos"));

        assertThrows(IllegalArgumentException.class,
                () -> service.verificarCodigoRecuperacion("a@gmail.com", "123456"));

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmarRecuperacion("a@gmail.com", "123456", "debil"));
    }
}
