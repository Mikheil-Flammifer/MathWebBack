package com.mathweb.security;

import com.mathweb.dto.request.UpdateVideoRequest;
import com.mathweb.dto.request.VideoChapterRequest;
import com.mathweb.entity.Category;
import com.mathweb.entity.User;
import com.mathweb.entity.Video;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.Role;
import com.mathweb.enums.VideoStatus;
import com.mathweb.exception.BadRequestException;
import com.mathweb.repository.CategoryRepository;
import com.mathweb.repository.UserRepository;
import com.mathweb.repository.VideoRepository;
import com.mathweb.service.VideoService;
import com.mathweb.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VideoCategoryIT extends AbstractIntegrationTest {
    @Autowired VideoService videos;
    @Autowired VideoRepository videoRepository;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;

    @Test
    void savesOrdersAndClearsVideoSectionsAndRejectsInvalidTimes() {
        String id = UUID.randomUUID().toString();
        User teacher = users.save(User.builder().firstName("Test").lastName("Teacher")
                .email(id + "@example.test").passwordHash("x").role(Role.TEACHER).active(true).emailVerified(true).build());
        Video video = videoRepository.save(Video.builder().title("Lesson " + id).filePath("videos/test.mp4")
                .uploadedBy(teacher).status(VideoStatus.PUBLISHED).durationSeconds(120L).free(true).build());
        UpdateVideoRequest update = new UpdateVideoRequest();
        update.setChapters(List.of(new VideoChapterRequest("Second", 60L), new VideoChapterRequest(" First ", 0L)));
        videos.updateVideo(video.getId(), update, teacher.getId());
        assertThat(videos.getVideoById(video.getId(), teacher.getId()).getChapters())
                .containsExactly(new VideoChapterRequest("First", 0L), new VideoChapterRequest("Second", 60L));
        update.setChapters(List.of(new VideoChapterRequest("A", 10L), new VideoChapterRequest("B", 10L)));
        assertThatThrownBy(() -> videos.updateVideo(video.getId(), update, teacher.getId()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("unique");
        update.setChapters(List.of(new VideoChapterRequest("Late", 120L)));
        assertThatThrownBy(() -> videos.updateVideo(video.getId(), update, teacher.getId()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("end of the video");
        update.setChapters(List.of());
        videos.updateVideo(video.getId(), update, teacher.getId());
        assertThat(videos.getVideoById(video.getId(), teacher.getId()).getChapters()).isEmpty();
    }

    @Test
    void savesMultipleSubcategoriesAndFiltersPublishedVideosByAllSelections() {
        String id = UUID.randomUUID().toString();
        Category main = categories.save(Category.builder().name("Main " + id).slug("main-" + id).build());
        Category a = categories.save(Category.builder().name("A " + id).slug("a-" + id).parent(main).build());
        Category b = categories.save(Category.builder().name("B " + id).slug("b-" + id).parent(main).build());
        Category other = categories.save(Category.builder().name("Other " + id).slug("other-" + id).build());
        Category wrong = categories.save(Category.builder().name("Wrong " + id).slug("wrong-" + id).parent(other).build());
        User teacher = users.save(User.builder().firstName("Test").lastName("Teacher")
                .email(id + "@example.test").passwordHash("x").role(Role.TEACHER).active(true).emailVerified(true).build());
        Video video = videoRepository.save(Video.builder().title("Practice " + id).filePath("videos/test.mp4")
                .uploadedBy(teacher).status(VideoStatus.PUBLISHED).difficultyLevel(DifficultyLevel.LEVEL_1_BEGINNER)
                .free(true).build());
        UpdateVideoRequest update = new UpdateVideoRequest();
        update.setCategoryId(main.getId());
        update.setSubcategoryIds(List.of(a.getId(), b.getId()));
        var saved = videos.updateVideo(video.getId(), update, teacher.getId());
        assertThat(saved.getCategories()).extracting(c -> c.getId()).containsExactlyInAnyOrder(main.getId(), a.getId(), b.getId());
        assertThat(videos.getAllVideos(0, 10, DifficultyLevel.LEVEL_1_BEGINNER, main.getId(), List.of(a.getId(), b.getId()), id,
                true, "standalone", "newest").getContent()).extracting(v -> v.getId()).containsExactly(video.getId());
        assertThat(videos.getAllVideos(0, 10, null, main.getId(), List.of(a.getId(), b.getId()), id,
                false, "all", "newest").getContent()).isEmpty();
        update.setSubcategoryIds(List.of(a.getId(), wrong.getId()));
        assertThatThrownBy(() -> videos.updateVideo(video.getId(), update, teacher.getId()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("one main category");
        assertThat(videos.getVideoById(video.getId(), teacher.getId()).getCategories()).hasSize(3);
    }
}
