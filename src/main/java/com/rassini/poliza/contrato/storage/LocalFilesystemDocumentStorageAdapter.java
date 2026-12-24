package com.rassini.poliza.contrato.storage;

import com.rassini.poliza.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
public class LocalFilesystemDocumentStorageAdapter implements DocumentStoragePort {

    private final Path rootDir;

    public LocalFilesystemDocumentStorageAdapter(
            @Value("${app.storage.documents-path:./storage/documentos}") String documentsPath) {
        this.rootDir = Paths.get(documentsPath).toAbsolutePath().normalize();
    }

    @Override
    public String store(String relativeSubdir, String originalFilename, byte[] content) {
        if (content == null || content.length == 0) {
            throw new BusinessException("No se puede almacenar un archivo vacío.");
        }
        String sanitized = sanitizeFilename(originalFilename);
        String uniqueName = UUID.randomUUID() + "_" + sanitized;
        Path targetDir = rootDir.resolve(relativeSubdir).normalize();
        if (!targetDir.startsWith(rootDir)) {
            throw new BusinessException("Ruta de almacenamiento inválida.");
        }
        Path targetFile = targetDir.resolve(uniqueName).normalize();
        if (!targetFile.startsWith(targetDir)) {
            throw new BusinessException("Nombre de archivo inválido.");
        }
        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, content);
            return rootDir.relativize(targetFile).toString().replace('\\', '/');
        } catch (IOException ex) {
            throw new BusinessException("Error al almacenar el documento original en disco: " + ex.getMessage());
        }
    }

    @Override
    public byte[] load(String storedPath) {
        Path resolved = resolveSafe(storedPath);
        if (!Files.exists(resolved)) {
            throw new BusinessException("El documento original no existe en el almacenamiento físico.");
        }
        try {
            return Files.readAllBytes(resolved);
        } catch (IOException ex) {
            throw new BusinessException("Error al leer el documento almacenado: " + ex.getMessage());
        }
    }

    @Override
    public boolean exists(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return false;
        }
        try {
            return Files.exists(resolveSafe(storedPath));
        } catch (Exception ex) {
            return false;
        }
    }

    private Path resolveSafe(String storedPath) {
        Path resolved = rootDir.resolve(storedPath).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new BusinessException("Acceso fuera del directorio de almacenamiento autorizado.");
        }
        return resolved;
    }

    private String sanitizeFilename(String filename) {
        String base = filename == null ? "contrato.pdf" : Paths.get(filename).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
