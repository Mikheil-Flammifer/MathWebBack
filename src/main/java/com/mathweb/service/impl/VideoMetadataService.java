package com.mathweb.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.MultimediaInfo;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class VideoMetadataService {

    private static final Logger log =
            LoggerFactory.getLogger(VideoMetadataService.class);

    @Value("${file.upload.s3.enabled:false}")
    private boolean objectStorage;

    @Value("${spring.servlet.multipart.location}")
    private String scratchDirectory;

    public long extractDuration(String filePath, MultipartFile upload) {
        if (!objectStorage) return extractDuration(filePath);

        Path scratch = null;
        try {
            Path directory = Files.createDirectories(Path.of(scratchDirectory));
            scratch = Files.createTempFile(directory, "video-probe-", ".tmp");
            upload.transferTo(scratch);
            return extractDuration(scratch.toString());
        } catch (IOException exception) {
            log.warn("Could not stage video for metadata extraction", exception);
            return 0L;
        } finally {
            if (scratch != null) {
                try {
                    Files.deleteIfExists(scratch);
                } catch (IOException exception) {
                    log.warn("Could not remove video metadata scratch file", exception);
                }
            }
        }
    }

    public long extractDuration(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) return 0L;

            MultimediaObject media = new MultimediaObject(file);
            MultimediaInfo info = media.getInfo();
            long durationMs = info.getDuration();
            return durationMs / 1000; // convert to seconds

        } catch (Exception e) {
            log.error("Could not extract video duration from: {}",
                    filePath, e);
            return 0L;
        }
    }
}
