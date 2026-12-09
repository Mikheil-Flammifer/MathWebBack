package com.mathweb.controller;

import com.mathweb.service.FileStorageService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;

@RestController
@ConditionalOnProperty(name = "file.upload.s3.enabled", havingValue = "true")
class ObjectImageController {
    private static final Map<String, MediaType> IMAGE_TYPES = Map.of(
            "jpg", MediaType.IMAGE_JPEG, "jpeg", MediaType.IMAGE_JPEG,
            "png", MediaType.IMAGE_PNG, "gif", MediaType.IMAGE_GIF,
            "webp", MediaType.parseMediaType("image/webp"));

    private final FileStorageService files;

    ObjectImageController(FileStorageService files) {
        this.files = files;
    }

    @GetMapping("/uploads/images/{filename:[a-zA-Z0-9_-][a-zA-Z0-9_.-]*}")
    ResponseEntity<Resource> image(@PathVariable String filename) {
        int dot = filename.lastIndexOf('.');
        MediaType type = dot < 0 ? null : IMAGE_TYPES.get(filename.substring(dot + 1).toLowerCase(Locale.ROOT));
        if (type == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(type).cacheControl(CacheControl.maxAge(Duration.ofHours(1)))
                .body(files.loadAsResource("images/" + filename));
    }
}
