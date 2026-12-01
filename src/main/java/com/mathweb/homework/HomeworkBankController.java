package com.mathweb.homework;

import com.mathweb.dto.response.ApiResponse;
import com.mathweb.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/homework/bank")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
public class HomeworkBankController {
    private final HomeworkBankService service;
    public HomeworkBankController(HomeworkBankService service) { this.service = service; }
    @GetMapping
    public ApiResponse<List<HomeworkViews.Template>> list(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success("Homework bank retrieved", service.list(user.getId()));
    }
    @GetMapping("/{id}")
    public ApiResponse<HomeworkViews.TemplateDetail> get(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return ApiResponse.success("Homework retrieved", service.get(user.getId(), id));
    }
    @PostMapping
    public ResponseEntity<ApiResponse<HomeworkViews.Template>> save(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody HomeworkRequests.SaveTemplate request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Homework saved", service.save(user.getId(), request)));
    }
    @PostMapping("/from-problems")
    public ResponseEntity<ApiResponse<HomeworkViews.Template>> saveLinked(@AuthenticationPrincipal UserPrincipal user,
            @Valid @RequestBody HomeworkRequests.SaveLinkedTemplate request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Homework saved", service.saveLinked(user.getId(), request)));
    }
    @PostMapping("/{id}/assign")
    public ResponseEntity<ApiResponse<Long>> assign(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
            @Valid @RequestBody HomeworkRequests.AssignTemplate request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Homework assigned", service.assign(user.getId(), id, request)));
    }
}
