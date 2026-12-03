package com.mathweb.controller;

import com.mathweb.dto.request.CreateProblemRequest;
import com.mathweb.dto.request.SubmitAnswerRequest;
import com.mathweb.dto.request.UpdateProblemRequest;
import com.mathweb.dto.response.AnswerResultResponse;
import com.mathweb.dto.response.ApiResponse;
import com.mathweb.dto.response.ProblemResponse;
import com.mathweb.dto.response.HintResponse;
import com.mathweb.dto.response.SolutionResponse;
import com.mathweb.dto.response.PageResponse;
import com.mathweb.enums.DifficultyLevel;
import com.mathweb.enums.ProblemType;
import com.mathweb.security.UserPrincipal;
import com.mathweb.service.ProblemService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/problems")
public class ProblemController {

    private final ProblemService problemService;

    public ProblemController(ProblemService problemService) {
        this.problemService = problemService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ProblemResponse>>> browse(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) List<Long> categoryIds,
            @RequestParam(required = false) DifficultyLevel difficulty,
            @RequestParam(required = false) ProblemType problemType,
            @RequestParam(defaultValue = "all") String source,
            @RequestParam(defaultValue = "all") String progress,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "difficulty") String sortBy,
            @RequestParam(defaultValue = "false") boolean descending,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Problems retrieved",
                problemService.browse(principal.getId(), categoryId, categoryIds, difficulty, problemType, source, progress, page, size, sortBy, descending, keyword)));
    }

    @GetMapping("/quest/{questId}")
    public ResponseEntity<ApiResponse<List<ProblemResponse>>> getProblemsByQuest(
            @PathVariable Long questId,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        List<ProblemResponse> problems = problemService.getProblemsByQuest(questId, userId);
        return ResponseEntity.ok(ApiResponse.success("Problems retrieved", problems));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProblemResponse>> getProblemById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = principal != null ? principal.getId() : null;
        ProblemResponse problem = problemService.getProblemById(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Problem retrieved", problem));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ProblemResponse>> createProblem(
            @Valid @RequestBody CreateProblemRequest request) {
        ProblemResponse problem = problemService.createProblem(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Problem created", problem));
    }

    @PostMapping("/submit")
    public ResponseEntity<ApiResponse<AnswerResultResponse>> submitAnswer(
            @Valid @RequestBody SubmitAnswerRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        AnswerResultResponse result = problemService.submitAnswer(request, principal.getId());
        return ResponseEntity.ok(ApiResponse.success("Answer submitted", result));
    }

    @PostMapping(value = "/{id}/image/question",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ProblemResponse>> uploadQuestionImage(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile image) {
        ProblemResponse problem = problemService.uploadQuestionImage(id, image);
        return ResponseEntity.ok(
                ApiResponse.success("Question image uploaded", problem));
    }

    @PostMapping(value = "/{id}/image/explanation",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ProblemResponse>> uploadExplanationImage(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile image) {
        ProblemResponse problem =
                problemService.uploadExplanationImage(id, image);
        return ResponseEntity.ok(
                ApiResponse.success("Explanation image uploaded", problem));
    }

    @DeleteMapping("/{id}/image/question")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ProblemResponse>> clearQuestionImage(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Question image removed",
                problemService.clearQuestionImage(id)));
    }

    @DeleteMapping("/{id}/image/explanation")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ProblemResponse>> clearExplanationImage(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Explanation image removed",
                problemService.clearExplanationImage(id)));
    }

    @PostMapping("/{id}/hint")
    public ResponseEntity<ApiResponse<HintResponse>> revealHint(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Hint revealed",
                problemService.revealHint(id, principal.getId())));
    }

    @PostMapping("/{id}/give-up")
    public ResponseEntity<ApiResponse<SolutionResponse>> giveUp(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success("Solution revealed",
                problemService.giveUp(id, principal.getId())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<ProblemResponse>> updateProblem(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProblemRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Problem updated",
                problemService.updateProblem(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteProblem(@PathVariable Long id) {
        problemService.deleteProblem(id);
        return ResponseEntity.ok(ApiResponse.success("Problem deleted"));
    }
}
