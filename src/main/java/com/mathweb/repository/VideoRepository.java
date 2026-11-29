package com.mathweb.repository;

import com.mathweb.entity.Video;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.VideoStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VideoRepository extends JpaRepository<Video, Long> {

    Page<Video> findByStatus(VideoStatus status, Pageable pageable);

    Page<Video> findByDifficultyLevelAndStatus(DifficultyLevel level, VideoStatus status, Pageable pageable);

    List<Video> findByQuestIdAndStatus(Long questId, VideoStatus status);

    @Query("SELECT v FROM Video v WHERE v.status = 'PUBLISHED' AND " +
            "LOWER(v.title) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<Video> searchByTitle(String keyword, Pageable pageable);

    @Modifying
    @Query("UPDATE Video v SET v.viewCount = v.viewCount + 1 WHERE v.id = :id")
    void incrementViewCount(Long id);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Video v SET v.quest = null WHERE v.quest.id = :questId")
    void detachFromQuest(@Param("questId") Long questId);

    @Query("""
       select v from Video v
       where v.status = :status
         and (:level is null or v.difficultyLevel = :level)
         and (:free is null or v.free = :free)
         and (:source = 'all' or (:source = 'standalone' and v.quest is null)
              or (:source = 'quest' and v.quest is not null))
         and lower(v.title) like lower(concat('%', :keyword, '%'))
         and (:noCategoryFilter = true or not exists (
             select wanted.id from Category wanted
             where wanted.id in :categoryIds and not exists (
                 select c.id from Video v2 join v2.categories c
                 where v2.id = v.id and (c.id = wanted.id or c.parent.id = wanted.id))))
       """)
    Page<Video> findFiltered(@Param("status") VideoStatus status,
                             @Param("categoryIds") List<Long> categoryIds,
                             @Param("noCategoryFilter") boolean noCategoryFilter,
                             @Param("level") DifficultyLevel level,
                             @Param("keyword") String keyword,
                             @Param("free") Boolean free,
                             @Param("source") String source,
                             Pageable pageable);

    /**
     * Staff listing: every status. status == null means all statuses,
     * uploaderId == null means all uploaders. keyword must never be null
     * (pass "" for no filter), because a null string parameter inside
     * lower(concat(...)) breaks on PostgreSQL with Hibernate 6.
     */
    @Query("""
       select v from Video v
       where (:status is null or v.status = :status)
         and (:uploaderId is null or v.uploadedBy.id = :uploaderId)
         and lower(v.title) like lower(concat('%', :keyword, '%'))
       """)
    Page<Video> findForStaff(@Param("status") VideoStatus status,
                             @Param("uploaderId") Long uploaderId,
                             @Param("keyword") String keyword,
                             Pageable pageable);

    @Query("SELECT COUNT(v) FROM Video v WHERE v.uploadedBy.id = :userId")
    long countByUploadedById(Long userId);

    long countByQuestIdAndStatus(Long questId, VideoStatus status);
}
