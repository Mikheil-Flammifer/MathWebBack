package com.mathweb.service.impl;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.Resource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ObjectMediaStorageTest {
    @Test
    void videoRangeSeeksDirectlyIntoTheObjectForAnExistingStoredPath() throws Exception {
        S3Client s3 = mock(S3Client.class);
        when(s3.headObject(org.mockito.ArgumentMatchers.<Consumer<HeadObjectRequest.Builder>>any()))
                .thenReturn(HeadObjectResponse.builder().contentLength(10L).eTag("\"version\"").build());
        when(s3.getObject(any(GetObjectRequest.class))).thenAnswer(call -> {
            var stream = new ByteArrayInputStream("56789".getBytes(StandardCharsets.UTF_8));
            return new ResponseInputStream<>(GetObjectResponse.builder().build(), AbortableInputStream.create(stream));
        });

        var storage = new ObjectMediaStorage(s3, "test-media");
        var mvc = MockMvcBuilders.standaloneSetup(new VideoResourceController(storage)).build();
        mvc.perform(get("/sample").header("Range", "bytes=5-7"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 5-7/10"))
                .andExpect(content().string("567"));

        var request = ArgumentCaptor.forClass(GetObjectRequest.class);
        verify(s3).getObject(request.capture());
        assertThat(request.getValue().bucket()).isEqualTo("test-media");
        assertThat(request.getValue().key()).isEqualTo("videos/example.mp4");
        assertThat(request.getValue().range()).isEqualTo("bytes=5-");
    }

    @RestController
    record VideoResourceController(ObjectMediaStorage storage) {
        @GetMapping("/sample")
        Resource sample() {
            return storage.read("D:\\media\\uploads\\videos\\example.mp4");
        }
    }
}
