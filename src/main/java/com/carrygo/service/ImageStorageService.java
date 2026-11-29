package com.carrygo.service;

import com.carrygo.entity.PackageImage;
import com.carrygo.entity.PackageRequest;
import com.carrygo.exception.ApiException;
import com.carrygo.repository.PackageImageRepository;
import com.cloudinary.Cloudinary;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
public class ImageStorageService {
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
    private static final int MAX_IMAGES_PER_PACKAGE = 5;
    private final ObjectProvider<Cloudinary> cloudinaryProvider;
    private final PackageImageRepository images;

    public ImageStorageService(ObjectProvider<Cloudinary> cloudinaryProvider, PackageImageRepository images) {
        this.cloudinaryProvider = cloudinaryProvider;
        this.images = images;
    }

    public PackageImage upload(PackageRequest request, MultipartFile file) {
        if (file.isEmpty()) throw ApiException.badRequest("Image file is empty");
        if (file.getSize() > MAX_IMAGE_SIZE) throw ApiException.badRequest("Image must be 5 MB or smaller");
        ensureCapacity(request);
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "Image file could not be read");
        }
        String format = detectFormat(content);
        String contentType = file.getContentType();
        if (format == null || contentType == null || !contentType.equalsIgnoreCase("image/" + format)) {
            throw ApiException.badRequest("Only valid JPEG, PNG, and WebP images are accepted");
        }
        Cloudinary cloudinary = cloudinaryProvider.getIfAvailable();
        if (cloudinary == null) throw new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "Image uploads are unavailable until Cloudinary is configured");
        Map<?, ?> result;
        try {
            result = cloudinary.uploader().upload(content, Map.of("resource_type", "image"));
        } catch (IOException exception) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_GATEWAY, "Image upload failed");
        }
        String url = (String) result.get("secure_url");
        String publicId = (String) result.get("public_id");
        if (url == null || publicId == null) throw new IllegalStateException("Cloudinary returned incomplete image metadata");
        Object size = result.get("bytes");
        try {
            return save(request, url, publicId, format,
                    size instanceof Number number ? number.longValue() : file.getSize(), nextOrder(request.getId()));
        } catch (RuntimeException exception) {
            try {
                cloudinary.uploader().destroy(publicId, Map.of("resource_type", "image"));
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    public void delete(PackageImage image) {
        Cloudinary cloudinary = cloudinaryProvider.getIfAvailable();
        if (cloudinary != null && image.getPublicId() != null && !image.getPublicId().isBlank()) {
            try {
                cloudinary.uploader().destroy(image.getPublicId(), Map.of("resource_type", "image"));
            } catch (IOException exception) {
                throw new ApiException(org.springframework.http.HttpStatus.BAD_GATEWAY, "Image deletion failed");
            }
        }
        images.delete(image);
    }

    private PackageImage save(PackageRequest request, String url, String publicId, String format, Long size, Integer order) {
        ensureCapacity(request);
        if (images.existsByPackageRequestIdAndDisplayOrder(request.getId(), order)) {
            throw ApiException.conflict("An image already uses this display order");
        }
        PackageImage image = new PackageImage();
        image.setPackageRequest(request);
        image.setImageUrl(url);
        image.setPublicId(publicId);
        image.setFormat(format);
        image.setFileSize(size);
        image.setDisplayOrder(order);
        return images.save(image);
    }

    private int nextOrder(Long packageId) {
        List<PackageImage> existing = images.findByPackageRequestIdOrderByDisplayOrderAsc(packageId);
        return existing.stream().mapToInt(PackageImage::getDisplayOrder).max().orElse(-1) + 1;
    }

    private void ensureCapacity(PackageRequest request) {
        if (images.findByPackageRequestIdOrderByDisplayOrderAsc(request.getId()).size() >= MAX_IMAGES_PER_PACKAGE) {
            throw ApiException.conflict("A package can have at most five images");
        }
    }

    private String detectFormat(byte[] content) {
        if (content.length >= 3 && (content[0] & 0xff) == 0xff && (content[1] & 0xff) == 0xd8
                && (content[2] & 0xff) == 0xff) return "jpeg";
        if (content.length >= 8 && (content[0] & 0xff) == 0x89 && content[1] == 'P' && content[2] == 'N'
                && content[3] == 'G' && content[4] == 0x0d && content[5] == 0x0a
                && content[6] == 0x1a && content[7] == 0x0a) return "png";
        if (content.length >= 12 && content[0] == 'R' && content[1] == 'I' && content[2] == 'F'
                && content[3] == 'F' && content[8] == 'W' && content[9] == 'E'
                && content[10] == 'B' && content[11] == 'P') return "webp";
        return null;
    }
}
