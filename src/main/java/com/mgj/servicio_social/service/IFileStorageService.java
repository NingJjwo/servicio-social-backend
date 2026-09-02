package com.mgj.servicio_social.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface IFileStorageService {
    String storeFile(MultipartFile file, String uploadDir, String fileName);
    Resource loadFileAsResource(String uploadDir, String fileName);
    void deleteFile(String uploadDir, String fileName);
}
