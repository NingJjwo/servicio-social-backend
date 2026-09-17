package com.mgj.servicio_social.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ImageService {

    public String getImageUrl(String imageName) {
        if (imageName == null || imageName.isBlank()) {
            return null;
        }
        return "/api/images/" + imageName;
    }
}
