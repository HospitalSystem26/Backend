package com.hospital.doctor_service.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    public String uploadDoctorPhoto(MultipartFile file, UUID doctorId) throws IOException {
        Map<?, ?> result = cloudinary.uploader().upload(
                file.getBytes(),
                ObjectUtils.asMap(
                        "folder", "hospital/doctors",
                        "public_id", "doctor_" + doctorId,
                        "overwrite", true,
                        "resource_type", "image",
                        "transformation", "w_400,h_400,c_fill,g_face,q_auto,f_auto"
                )
        );
        return (String) result.get("secure_url");
    }

    public void deletePhoto(String publicId) {
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (IOException e) {
            log.error("Failed to delete photo from Cloudinary: {}", e.getMessage());
        }
    }
}
