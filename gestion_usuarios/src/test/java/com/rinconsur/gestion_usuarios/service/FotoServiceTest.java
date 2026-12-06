package com.rinconsur.gestion_usuarios.service;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import com.rinconsur.gestion_usuarios.exception.RecursoNoEncontradoException;

@DisplayName("Test Unitario de FotoService")
public class FotoServiceTest {

    @TempDir
    Path tempDir;

    private FotoService fotoService;

    @BeforeEach
    void setUp() throws Exception {
        fotoService = new FotoService(tempDir.toString());
    }

    @Test
    @DisplayName("Guardar JPG y PNG válidos crea el archivo y retorna la ruta pública")
    void guardar_jpgYPngValidos_retornaRuta() throws Exception {
        byte[] jpgHeader = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x11 };
        MockMultipartFile jpg = new MockMultipartFile("foto", "perfil.jpg", "image/jpeg", jpgHeader);

        String rutaJpg = fotoService.guardar(1L, jpg);
        assertTrue(rutaJpg.startsWith("/api/usuarios/fotos/usuario-1-"));
        assertTrue(rutaJpg.endsWith(".jpg"));
        assertEquals("image/jpeg", fotoService.tipoContenido(rutaJpg));

        byte[] pngHeader = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00 };
        MockMultipartFile png = new MockMultipartFile("foto", "perfil.png", "image/png", pngHeader);

        String rutaPng = fotoService.guardar(2L, png);
        assertTrue(rutaPng.endsWith(".png"));
        assertEquals("image/png", fotoService.tipoContenido(rutaPng));
    }

    @Test
    @DisplayName("Guardar rechaza archivo vacío, mayor a 2 MB o formato no permitido")
    void guardar_archivosInvalidos_lanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> fotoService.guardar(1L, null));

        MockMultipartFile vacio = new MockMultipartFile("foto", "vacio.jpg", "image/jpeg", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> fotoService.guardar(1L, vacio));

        byte[] muyGrande = new byte[2 * 1024 * 1024 + 10];
        MockMultipartFile pesado = new MockMultipartFile("foto", "grande.jpg", "image/jpeg", muyGrande);
        assertThrows(IllegalArgumentException.class, () -> fotoService.guardar(1L, pesado));

        MockMultipartFile txt = new MockMultipartFile("foto", "doc.txt", "text/plain", "hola mundo".getBytes());
        assertThrows(IllegalArgumentException.class, () -> fotoService.guardar(1L, txt));
    }

    @Test
    @DisplayName("Cargar retorna el recurso si existe y lanza 404 si no existe o intenta path traversal")
    void cargar_existenteYNoExistente() throws Exception {
        byte[] pngHeader = new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00 };
        MockMultipartFile png = new MockMultipartFile("foto", "a.png", "image/png", pngHeader);
        String ruta = fotoService.guardar(1L, png);
        String nombre = ruta.substring("/api/usuarios/fotos/".length());

        Resource res = fotoService.cargar(nombre);
        assertTrue(res.exists());

        assertThrows(RecursoNoEncontradoException.class, () -> fotoService.cargar("inexistente.png"));
        assertThrows(RecursoNoEncontradoException.class, () -> fotoService.cargar("../secreto.png"));
    }

    @Test
    @DisplayName("Reemplazar elimina la foto anterior e ignora rutas nulas o externas")
    void reemplazar_eliminaFotoAnterior() throws Exception {
        byte[] jpgHeader = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 };
        MockMultipartFile jpg = new MockMultipartFile("foto", "a.jpg", "image/jpeg", jpgHeader);
        String ruta = fotoService.guardar(1L, jpg);
        String nombre = ruta.substring("/api/usuarios/fotos/".length());
        Path archivoFisico = tempDir.resolve(nombre);
        assertTrue(Files.exists(archivoFisico));

        fotoService.reemplazar(null);
        fotoService.reemplazar("/otra/ruta/foto.jpg");
        fotoService.reemplazar("/api/usuarios/fotos/../../fuera.jpg");
        assertTrue(Files.exists(archivoFisico));

        fotoService.reemplazar(ruta);
        assertFalse(Files.exists(archivoFisico));
    }
}
