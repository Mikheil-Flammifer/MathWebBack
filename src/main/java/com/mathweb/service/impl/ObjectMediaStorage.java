package com.mathweb.service.impl;

import com.mathweb.exception.AppException;
import com.mathweb.exception.FileStorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.AbstractResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.io.InputStream;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(name = "file.upload.s3.enabled", havingValue = "true")
class ObjectMediaStorage {
    private static final Logger log = LoggerFactory.getLogger(ObjectMediaStorage.class);
    private static final Pattern MEDIA_KEY = Pattern.compile("(?:images|videos)/[a-zA-Z0-9_-][a-zA-Z0-9_.-]*");

    private final S3Client s3;
    private final String bucket;

    ObjectMediaStorage(S3Client s3, @Value("${file.upload.s3.bucket}") String bucket) {
        if (bucket.isBlank()) throw new IllegalStateException("MEDIA_S3_BUCKET is required");
        this.s3 = s3;
        this.bucket = bucket;
    }

    void store(String key, MultipartFile file) {
        try (InputStream stream = file.getInputStream()) {
            s3.putObject(request -> request.bucket(bucket).key(key).contentType(file.getContentType()),
                    RequestBody.fromInputStream(stream, file.getSize()));
        } catch (IOException | SdkException exception) {
            throw unavailable("write", exception);
        }
    }

    void delete(String path) {
        try {
            s3.deleteObject(request -> request.bucket(bucket).key(objectKey(path)));
        } catch (AppException exception) {
            log.warn("Ignored deletion of a path outside the media key format");
        } catch (SdkException exception) {
            log.warn("Object storage delete failed: {}", exception.getClass().getSimpleName());
        }
    }

    Resource read(String path) {
        String key = objectKey(path);
        try {
            var metadata = s3.headObject(request -> request.bucket(bucket).key(key));
            return new MediaResource(key, metadata.contentLength(), metadata.eTag());
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) throw missing();
            throw unavailable("read metadata", exception);
        } catch (SdkException exception) {
            throw unavailable("read metadata", exception);
        }
    }

    private static String objectKey(String path) {
        if (path == null) throw missing();
        String value = path.replace('\\', '/');
        int separator = value.lastIndexOf('/');
        if (separator < 0) throw missing();
        String key = value.substring(value.lastIndexOf('/', separator - 1) + 1);
        if (!MEDIA_KEY.matcher(key).matches()) throw missing();
        return key;
    }

    private static AppException missing() {
        return new AppException("File not found", HttpStatus.NOT_FOUND);
    }

    private static FileStorageException unavailable(String operation, Exception exception) {
        log.warn("Object storage {} failed: {}", operation, exception.getClass().getSimpleName());
        return new FileStorageException("Object storage operation failed");
    }

    private final class MediaResource extends AbstractResource {
        private final String key;
        private final long length;
        private final String etag;

        private MediaResource(String key, long length, String etag) {
            this.key = key;
            this.length = length;
            this.etag = etag;
        }

        @Override public String getDescription() { return key; }
        @Override public String getFilename() { return key.substring(key.indexOf('/') + 1); }
        @Override public long contentLength() { return length; }

        @Override
        public InputStream getInputStream() {
            return new InputStream() {
                private long position;
                private ResponseInputStream<GetObjectResponse> stream;

                @Override
                public long skip(long count) {
                    long skipped = Math.min(Math.max(0, count), length - position);
                    if (skipped > 0) {
                        abort();
                        position += skipped;
                    }
                    return skipped;
                }

                @Override
                public int read() throws IOException {
                    if (position == length) return -1;
                    int value = open().read();
                    if (value >= 0) position++;
                    return value;
                }

                @Override
                public int read(byte[] buffer, int offset, int count) throws IOException {
                    java.util.Objects.checkFromIndexSize(offset, count, buffer.length);
                    if (count == 0) return 0;
                    if (position == length) return -1;
                    int read = open().read(buffer, offset, count);
                    if (read > 0) position += read;
                    return read;
                }

                @Override
                public void close() throws IOException {
                    if (stream == null) return;
                    if (position == length) stream.close();
                    else abort();
                    stream = null;
                }

                private ResponseInputStream<GetObjectResponse> open() {
                    if (stream == null) {
                        // Spring's range converter skips to the requested offset before copying.
                        var request = GetObjectRequest.builder().bucket(bucket).key(key).ifMatch(etag);
                        if (position > 0) request.range("bytes=" + position + "-");
                        try {
                            stream = s3.getObject(request.build());
                        } catch (SdkException exception) {
                            throw unavailable("stream", exception);
                        }
                    }
                    return stream;
                }

                private void abort() {
                    if (stream != null) {
                        stream.abort();
                        stream = null;
                    }
                }
            };
        }
    }
}
