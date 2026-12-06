package com.rinconsur.gestion_usuarios.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import com.rinconsur.gestion_usuarios.dto.ActualizarDatosRequest;
import com.rinconsur.gestion_usuarios.dto.CambiarClaveRequest;
import com.rinconsur.gestion_usuarios.dto.ColaboradorRequest;
import com.rinconsur.gestion_usuarios.dto.LoginRequest;
import com.rinconsur.gestion_usuarios.dto.MensajeResponse;
import com.rinconsur.gestion_usuarios.dto.PerfilPropioRequest;
import com.rinconsur.gestion_usuarios.dto.RecuperacionRequest;
import com.rinconsur.gestion_usuarios.model.Usuario;
import com.rinconsur.gestion_usuarios.service.FotoService;
import com.rinconsur.gestion_usuarios.service.UsuarioService;

@ExtendWith(MockitoExtension.class)
@DisplayName("Test Unitario de UsuarioController")
public class UsuarioControllerTest {

    @Mock
    private UsuarioService service;

    @Mock
    private FotoService fotoService;

    @InjectMocks
    private UsuarioController controller;

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Ana Perez");
        u.setCorreo("ana@gmail.com");
        return u;
    }

    @Test
    @DisplayName("Listar retorna 200 con los usuarios")
    void listar_retorna200() {
        when(service.listar()).thenReturn(List.of(usuario()));

        ResponseEntity<List<Usuario>> r = controller.listar();

        assertEquals(200, r.getStatusCode().value());
        assertEquals(1, r.getBody().size());
    }

    @Test
    @DisplayName("Buscar por correo existente retorna 200")
    void buscarPorCorreo_existente_retorna200() {
        when(service.buscarPorCorreo("ana@gmail.com")).thenReturn(usuario());

        ResponseEntity<?> r = controller.buscarPorCorreo("ana@gmail.com");

        assertEquals(200, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Buscar por correo inexistente retorna 404")
    void buscarPorCorreo_inexistente_retorna404() {
        when(service.buscarPorCorreo("x@gmail.com")).thenThrow(new IllegalArgumentException("Usuario no encontrado."));

        ResponseEntity<?> r = controller.buscarPorCorreo("x@gmail.com");

        assertEquals(404, r.getStatusCode().value());
        assertEquals("Usuario no encontrado.", ((MensajeResponse) r.getBody()).getMensaje());
    }

    @Test
    @DisplayName("Login correcto retorna 200")
    void login_correcto_retorna200() {
        LoginRequest body = new LoginRequest();
        body.setCorreo("ana@gmail.com");
        body.setPassword("Clave123!");
        when(service.login("ana@gmail.com", "Clave123!")).thenReturn(usuario());

        ResponseEntity<?> r = controller.login(body);

        assertEquals(200, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Login con clave incorrecta retorna 401")
    void login_claveIncorrecta_retorna401() {
        LoginRequest body = new LoginRequest();
        body.setCorreo("ana@gmail.com");
        body.setPassword("mala");
        when(service.login("ana@gmail.com", "mala")).thenThrow(new IllegalArgumentException("Contraseña incorrecta."));

        ResponseEntity<?> r = controller.login(body);

        assertEquals(401, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Login con cuenta deshabilitada retorna 403")
    void login_cuentaDeshabilitada_retorna403() {
        LoginRequest body = new LoginRequest();
        body.setCorreo("ana@gmail.com");
        body.setPassword("Clave123!");
        when(service.login("ana@gmail.com", "Clave123!")).thenThrow(new IllegalStateException("Tu cuenta está deshabilitada."));

        ResponseEntity<?> r = controller.login(body);

        assertEquals(403, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Crear colaborador delega en el servicio y retorna 200")
    void crearColaborador_retorna200() {
        ColaboradorRequest body = new ColaboradorRequest();
        body.setNombre("Ana Perez");
        body.setCorreo("ana@gmail.com");
        body.setRut("12345678-9");
        body.setPerfil("P-04");
        body.setRol("OBSERVADOR");
        when(service.crearColaboradorConClaveTemporal("Ana Perez", "ana@gmail.com", "12345678-9", "P-04", "OBSERVADOR"))
                .thenReturn(Map.of("id", 2L));

        ResponseEntity<?> r = controller.crearColaborador(body);

        assertEquals(200, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Cambiar activo y perfil delegan en el servicio y retornan 200")
    void cambiarActivoYPerfil_retornan200() {
        Usuario u = usuario();
        when(service.cambiarEstadoActivo(2L, 1L, false)).thenReturn(u);
        when(service.cambiarPerfil(2L, 1L, "P-02", "SUPERVISOR")).thenReturn(u);

        assertEquals(200, controller.cambiarActivo(2L, 1L, false).getStatusCode().value());
        assertEquals(200, controller.cambiarPerfil(2L, 1L, "P-02", "SUPERVISOR").getStatusCode().value());
    }

    @Test
    @DisplayName("Cambiar clave retorna mensaje de éxito")
    void cambiarClave_retornaMensaje() {
        CambiarClaveRequest body = new CambiarClaveRequest();
        body.setCorreo("ana@gmail.com");
        body.setClaveActual("Vieja123!");
        body.setClaveNueva("Nueva123!");

        ResponseEntity<?> r = controller.cambiarClave(body);

        verify(service).cambiarClave("ana@gmail.com", "Vieja123!", "Nueva123!", false);
        assertEquals("Contraseña actualizada correctamente.", ((MensajeResponse) r.getBody()).getMensaje());
    }

    @Test
    @DisplayName("Generar clave temporal delega en el servicio")
    void generarClaveTemporal_retorna200() {
        when(service.generarClaveTemporal(2L, 1L)).thenReturn(Map.of("correo", "bob@gmail.com"));

        ResponseEntity<?> r = controller.generarClaveTemporal(2L, 1L);

        assertEquals(200, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Actualizar datos envía id, solicitante, nombre y correo")
    void actualizarDatos_delegaEnServicio() {
        ActualizarDatosRequest body = new ActualizarDatosRequest();
        body.setNombre("Ana Maria");
        body.setCorreo("ana@gmail.com");
        Usuario actualizado = usuario();
        actualizado.setNombre("Ana Maria");
        when(service.actualizarDatos(1L, 1L, "Ana Maria", "ana@gmail.com")).thenReturn(actualizado);

        ResponseEntity<?> r = controller.actualizarDatos(1L, 1L, body);

        assertEquals("Ana Maria", ((Usuario) r.getBody()).getNombre());
    }

    @Test
    @DisplayName("Actualizar perfil propio envía correo y descripción")
    void actualizarPerfilPropio_delegaEnServicio() {
        PerfilPropioRequest body = new PerfilPropioRequest();
        body.setCorreo("ana@gmail.com");
        body.setDescripcion("Hola");
        when(service.actualizarPerfilPropio("ana@gmail.com", "Hola")).thenReturn(usuario());

        ResponseEntity<?> r = controller.actualizarPerfilPropio(body);

        assertEquals(200, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Subir foto delega en el servicio y retorna 200")
    void subirFoto_retorna200() {
        MockMultipartFile foto = new MockMultipartFile("foto", "a.png", "image/png", new byte[] { 1, 2 });
        when(service.subirFoto("ana@gmail.com", foto)).thenReturn(usuario());

        ResponseEntity<?> r = controller.subirFoto("ana@gmail.com", foto);

        assertEquals(200, r.getStatusCode().value());
    }

    @Test
    @DisplayName("Solicitar recuperación retorna el mensaje neutral")
    void solicitarRecuperacion_retornaMensaje() {
        RecuperacionRequest body = new RecuperacionRequest();
        body.setCorreo("ana@gmail.com");
        when(service.solicitarRecuperacionNeutral("ana@gmail.com")).thenReturn(Map.of("mensaje", "ok"));

        ResponseEntity<Map<String, String>> r = controller.solicitarRecuperacion(body);

        assertEquals("ok", r.getBody().get("mensaje"));
    }

    @Test
    @DisplayName("Verificar código retorna 'Código válido.'")
    void verificarCodigo_retornaMensaje() {
        RecuperacionRequest body = new RecuperacionRequest();
        body.setCorreo("ana@gmail.com");
        body.setCodigo("123456");

        ResponseEntity<?> r = controller.verificarCodigo(body);

        verify(service).verificarCodigoRecuperacion("ana@gmail.com", "123456");
        assertEquals("Código válido.", ((MensajeResponse) r.getBody()).getMensaje());
    }

    @Test
    @DisplayName("Confirmar recuperación retorna mensaje de éxito")
    void confirmarRecuperacion_retornaMensaje() {
        RecuperacionRequest body = new RecuperacionRequest();
        body.setCorreo("ana@gmail.com");
        body.setCodigo("123456");
        body.setNuevaClave("Nueva123!");

        ResponseEntity<?> r = controller.confirmarRecuperacion(body);

        verify(service).confirmarRecuperacion("ana@gmail.com", "123456", "Nueva123!");
        assertEquals("Contraseña restablecida con éxito.", ((MensajeResponse) r.getBody()).getMensaje());
    }

    @Test
    @DisplayName("Ver foto retorna el archivo con su tipo de contenido")
    void verFoto_retornaArchivo() {
        Resource recurso = new ByteArrayResource(new byte[] {1, 2, 3});
        when(fotoService.cargar("a.png")).thenReturn(recurso);
        when(fotoService.tipoContenido("a.png")).thenReturn("image/png");

        ResponseEntity<Resource> r = controller.verFoto("a.png");

        assertEquals(200, r.getStatusCode().value());
        assertEquals("image/png", r.getHeaders().getContentType().toString());
        assertSame(recurso, r.getBody());
    }
}
