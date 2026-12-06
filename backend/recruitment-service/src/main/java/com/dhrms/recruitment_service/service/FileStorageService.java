package com.dhrms.recruitment_service.service;

import com.dhrms.recruitment_service.exception.BadRequestException;
import com.dhrms.recruitment_service.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path root;

    public FileStorageService(@Value("${app.storage.upload-dir}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create upload directory " + root, e);
        }
    }

    /** Valide et enregistre le fichier. Retourne le nom généré (UUID + extension). */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is required");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String extension;
        if (original.endsWith(".pdf")) {
            extension = "pdf";
        } else if (original.endsWith(".docx")) {
            extension = "docx";
        } else {
            throw new BadRequestException("Only PDF and DOCX files are accepted");
        }

        // Le type MIME et l'extension viennent du client : on vérifie aussi le contenu réel.
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(4);
            if (!matchesSignature(extension, header)) {
                throw new BadRequestException("File content does not match its extension");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }

        // Le nom d'origine n'est JAMAIS utilisé pour le chemin (évite le path traversal).
        String storedName = UUID.randomUUID() + "." + extension;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(storedName));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot store file", e);
        }
        return storedName;
    }

    public Resource load(String storedName) {
        Path path = root.resolve(storedName).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new ResourceNotFoundException("File not found");
        }
        return new FileSystemResource(path);
    }

    public void deleteQuietly(String storedName) {
        if (storedName == null) {
            return;
        }
        try {
            Path path = root.resolve(storedName).normalize();
            if (path.startsWith(root)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ignored) {
            // un fichier orphelin n'est pas bloquant
        }
    }

    private boolean matchesSignature(String extension, byte[] h) {
        if ("pdf".equals(extension)) {   // "%PDF"
            return h.length >= 4 && h[0] == 0x25 && h[1] == 0x50 && h[2] == 0x44 && h[3] == 0x46;
        }
        return h.length >= 2 && h[0] == 0x50 && h[1] == 0x4B;   // DOCX = archive ZIP ("PK")
    }
}