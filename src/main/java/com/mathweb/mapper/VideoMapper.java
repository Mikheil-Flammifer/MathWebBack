package com.mathweb.mapper;

import com.mathweb.dto.response.UploaderResponse;
import com.mathweb.dto.response.VideoResponse;
import com.mathweb.entity.User;
import com.mathweb.entity.Video;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VideoMapper {

    @Mapping(target = "questId",
            expression = "java(video.getQuest() != null ? video.getQuest().getId() : null)")
    @Mapping(target = "questTitle",
            expression = "java(video.getQuest() != null ? video.getQuest().getTitle() : null)")
    @Mapping(target = "commentCount", constant = "0L")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "parentCategoryId", source = "category.parent.id")
    @Mapping(target = "parentCategoryName", source = "category.parent.name")
    @Mapping(target = "streamUrl", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "chapters", ignore = true)
    VideoResponse toResponse(Video video);

    // Used automatically for Video.uploadedBy (same name, User -> UploaderResponse).
    UploaderResponse toUploader(User user);
}
