package com.rinconsur.gestion_usuarios.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.rinconsur.gestion_usuarios.exception.RecursoNoEncontradoException;

@Service
public class FotoService {

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final String RUTA_PUBLICA = "/api/usuarios/fotos/";

    private final Path carpeta;

    public FotoService(@Value("${fotos.directorio:uploads/fotos}") String directorio) throws IOException {
        this.carpeta = Paths.get(directorio).toAbsolutePath().normalize();
        Files.createDirectories(carpeta);
    }

    public String guardar(Long idUsuario, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Selecciona una imagen.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("La imagen no puede superar los 2 MB.");
        }
        byte[] contenido;
        try (InputStream in = archivo.getInputStream()) {
            contenido = in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer la imagen.");
        }
        String extension = detectarExtension(contenido);
        if (extension == null) {
            throw new IllegalArgumentException("Solo se permiten imágenes JPG o PNG.");
        }
        String nombre = "usuario-" + idUsuario + "-" + System.currentTimeMillis() + "." + extension;
        try {
            Files.write(carpeta.resolve(nombre), contenido);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la imagen.");
        }
        return RUTA_PUBLICA + nombre;
    }

    public void reemplazar(String rutaAnterior) {
        if (rutaAnterior == null || !rutaAnterior.startsWith(RUTA_PUBLICA)) {
            return;
        }
        try {
            Path anterior = carpeta.resolve(rutaAnterior.substring(RUTA_PUBLICA.length())).normalize();
            if (anterior.startsWith(carpeta)) {
                Files.deleteIfExists(anterior);
            }
        } catch (IOException ignorado) {
        }
    }

    public Resource cargar(String nombre) {
        Path ruta = carpeta.resolve(nombre).normalize();
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw new RecursoNoEncontradoException("La foto no existe.");
        }
        return new PathResource(ruta);
    }

    public String tipoContenido(String nombre) {
        return nombre.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
    }

    private String detectarExtension(byte[] b) {
        if (b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        return null;
    }
}
