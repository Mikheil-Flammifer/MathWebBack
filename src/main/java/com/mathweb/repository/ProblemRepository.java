package com.mathweb.repository;

import com.mathweb.entity.Problem;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Repository
public interface ProblemRepository extends JpaRepository<Problem, Long> {

    @Query("""
       select p from Problem p left join p.quest q left join p.category primaryCategory
       where (:staff = true or q is null or q.published = true)
         and (:staff = true or p.staffOnly = false)
         and (:difficulty is null or p.difficultyLevel = :difficulty)
         and (:problemType is null or p.problemType = :problemType)
         and (:keyword = '' or (q is null and locate(:keyword, lower(coalesce(p.questionText, ''))) > 0)
              or (:staff = true and locate(:keyword, lower(coalesce(p.questionText, ''))) > 0))
         and (:source = 'all' or (:source = 'standalone' and q is null)
              or (:source = 'quest' and q is not null))
         and (:progress = 'all'
              or (:progress = 'completed' and exists (
                  select a.id from ProblemAttempt a where a.problem = p and a.user.id = :userId and a.solved = true))
              or (:progress = 'unfinished' and not exists (
                  select a.id from ProblemAttempt a where a.problem = p and a.user.id = :userId and a.solved = true)))
         and (:noCategoryFilter = true or not exists (
             select wanted.id from Category wanted
             where wanted.id in :categoryIds and not exists (
                 select c.id from Problem p2 join p2.categories c
                 where p2.id = p.id and (c.id = wanted.id or c.parent.id = wanted.id))))
       """)
    Page<Problem> browse(@Param("staff") boolean staff, @Param("difficulty") DifficultyLevel difficulty,
                         @Param("categoryIds") List<Long> categoryIds, @Param("noCategoryFilter") boolean noCategoryFilter,
                         @Param("problemType") ProblemType problemType,
                         @Param("source") String source, @Param("progress") String progress,
                         @Param("userId") Long userId, @Param("keyword") String keyword, Pageable pageable);

    List<Problem> findByQuestIdOrderByOrderIndexAsc(Long questId);

    List<Problem> findByDifficultyLevel(DifficultyLevel level);

    List<Problem> findByProblemType(ProblemType type);

    @Query("SELECT COUNT(p) FROM Problem p WHERE p.quest.id = :questId")
    int countByQuestId(Long questId);

    @Query("SELECT p FROM Problem p WHERE p.quest.id = :questId AND p.problemType = :type ORDER BY p.orderIndex ASC")
    List<Problem> findByQuestIdAndType(Long questId, ProblemType type);

    @Query("SELECT p.category.id, COUNT(p) FROM Problem p LEFT JOIN p.quest q " +
            "WHERE p.category IS NOT NULL AND p.staffOnly = false AND (q IS NULL OR q.published = true) " +
            "GROUP BY p.category.id")
    List<Object[]> countPublishedByCategory();

    @Query("""
       select p from Problem p
       left join fetch p.category c
       left join fetch c.parent
       where p.quest.id = :questId
       order by p.orderIndex asc
       """)
    List<Problem> findByQuestIdWithCategory(@Param("questId") Long questId);
}
