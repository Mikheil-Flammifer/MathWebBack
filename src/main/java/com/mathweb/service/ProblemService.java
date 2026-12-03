package com.mathweb.service;

import com.mathweb.dto.request.CreateProblemRequest;
import com.mathweb.dto.request.SubmitAnswerRequest;
import com.mathweb.dto.request.UpdateProblemRequest;
import com.mathweb.dto.response.AnswerResultResponse;
import com.mathweb.dto.response.HintResponse;
import com.mathweb.dto.response.ProblemResponse;
import com.mathweb.dto.response.SolutionResponse;
import com.mathweb.dto.response.PageResponse;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProblemService {
    ProblemResponse createProblem(CreateProblemRequest request);
    ProblemResponse getProblemById(Long id, Long userId);
    ProblemResponse uploadQuestionImage(Long problemId, MultipartFile image);
    ProblemResponse uploadExplanationImage(Long problemId, MultipartFile image);
    ProblemResponse updateProblem(Long id, UpdateProblemRequest request);
    ProblemResponse clearQuestionImage(Long problemId);
    ProblemResponse clearExplanationImage(Long problemId);
    HintResponse revealHint(Long problemId, Long userId);
    SolutionResponse giveUp(Long problemId, Long userId);
    List<ProblemResponse> getProblemsByQuest(Long questId, Long userId);
    PageResponse<ProblemResponse> browse(Long userId, Long categoryId, List<Long> categoryIds, DifficultyLevel difficulty, ProblemType problemType,
                                         String source, String progress, int page, int size, String sortBy, boolean descending, String keyword);
    default PageResponse<ProblemResponse> browse(Long userId, Long categoryId, List<Long> categoryIds, DifficultyLevel difficulty, ProblemType problemType,
                                         String source, String progress, int page, int size, String sortBy, boolean descending) {
        return browse(userId, categoryId, categoryIds, difficulty, problemType, source, progress, page, size, sortBy, descending, "");
    }
    AnswerResultResponse submitAnswer(SubmitAnswerRequest request, Long userId);
    void deleteProblem(Long id);
}
