package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
public class FileStorageServiceImpl implements IFileStorageService {

    @Override
    public String storeFile(MultipartFile file, String uploadDir, String fileName) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Archivo inválido o vacío.");
        }

        try {
            Path fileStorageLocation = resolveStorageLocation(uploadDir);
            String extension = extraerExtension(file.getOriginalFilename());
            String cleanFileName = StringUtils.cleanPath(fileName + extension);
            Path targetLocation = fileStorageLocation.resolve(cleanFileName);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return cleanFileName;
        } catch (IOException ex) {
            throw new RuntimeException("No se pudo guardar el archivo.", ex);
        }
    }

    @Override
    public Resource loadFileAsResource(String uploadDir, String fileName) {
        try {
            Path filePath = resolveStorageLocation(uploadDir).resolve(fileName).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("No se encontró o no se puede leer el archivo: " + fileName);
        } catch (ResourceNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResourceNotFoundException("No se encontró el archivo: " + fileName);
        }
    }


    @Override
    public void deleteFile(String uploadDir, String fileName) {
        try {
            Path filePath = resolveStorageLocation(uploadDir).resolve(fileName).normalize();
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            throw new RuntimeException("No se pudo eliminar el archivo: " + fileName, ex);
        }
    }

    private Path resolveStorageLocation(String uploadDir) throws IOException {
        Path location = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(location);
        return location;
    }

    private String extraerExtension(String originalName) {
        if (originalName != null && originalName.contains(".")) {
            return originalName.substring(originalName.lastIndexOf("."));
        }
        return "";
    }
}
