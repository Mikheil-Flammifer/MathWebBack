package com.mathweb.exam;
import com.mathweb.dto.response.*;
import com.mathweb.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/exams")
public class ExamController {
    private final ExamService service;
    public ExamController(ExamService service) { this.service=service; }
    @GetMapping public ApiResponse<PageResponse<ExamViews.Summary>> list(@AuthenticationPrincipal UserPrincipal u,@RequestParam(defaultValue="0") int page) { return ApiResponse.success("Exams",service.list(u.getId(),page)); }
    @PostMapping @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ApiResponse<ExamViews.Detail> create(@AuthenticationPrincipal UserPrincipal u,@Valid @RequestBody ExamRequests.Create r) { return ApiResponse.success("Exam assigned",service.create(u.getId(),r)); }
    @GetMapping("/templates") @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ApiResponse<List<ExamViews.Template>> templates() { return ApiResponse.success("Exam templates",service.templates()); }
    @PostMapping("/templates/{code}/assign") @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ApiResponse<ExamViews.Detail> assignTemplate(@AuthenticationPrincipal UserPrincipal u,@PathVariable String code,@Valid @RequestBody ExamRequests.AssignTemplate r) { return ApiResponse.success("Exam assigned",service.assignTemplate(u.getId(),code,r.studentId())); }
    @GetMapping("/{id}") public ApiResponse<ExamViews.Detail> get(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id) { return ApiResponse.success("Exam",service.get(u.getId(),id)); }
    @GetMapping("/{id}/history") public ApiResponse<List<ExamViews.History>> history(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id) { return ApiResponse.success("Progress",service.history(u.getId(),id)); }
    @PostMapping("/{id}/start") @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<ExamViews.Started> start(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id) { return ApiResponse.success("Exam started",service.start(u.getId(),id)); }
    @PostMapping("/{id}/heartbeat") public ApiResponse<ExamViews.Detail> heartbeat(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id,@Valid @RequestBody ExamRequests.Session r) { return ApiResponse.success("Exam",service.heartbeat(u.getId(),id,r.token())); }
    @PutMapping("/{id}/answers/{questionId}") public ApiResponse<ExamViews.Detail> answer(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id,@PathVariable Long questionId,@Valid @RequestBody ExamRequests.Answer r) { return ApiResponse.success("Answer saved",service.answer(u.getId(),id,questionId,r)); }
    @PostMapping("/{id}/finish") public ApiResponse<ExamViews.Detail> finish(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id,@Valid @RequestBody ExamRequests.Finish r) { return ApiResponse.success("Exam finished",service.finish(u.getId(),id,r.attemptId(),r.reason())); }
    @PostMapping("/{id}/retake") @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ApiResponse<ExamViews.Detail> retake(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id) { return ApiResponse.success("Retake granted",service.retake(u.getId(),id)); }
    @PostMapping("/{id}/followup") @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ApiResponse<ExamViews.Detail> followup(@AuthenticationPrincipal UserPrincipal u,@PathVariable Long id) { return ApiResponse.success("Follow-up assigned",service.followup(u.getId(),id)); }
}
