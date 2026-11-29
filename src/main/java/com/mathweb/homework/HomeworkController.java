package com.mathweb.homework;

import com.mathweb.dto.response.ApiResponse;
import com.mathweb.dto.response.PageResponse;
import com.mathweb.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/homework")
public class HomeworkController {
    private final HomeworkService service;

    public HomeworkController(HomeworkService service) { this.service = service; }

    @PostMapping("/invitations")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ResponseEntity<ApiResponse<Void>> invite(@AuthenticationPrincipal UserPrincipal user,
                                                    @Valid @RequestBody HomeworkRequests.Invite request) {
        service.invite(user.getId(), request.studentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Invitation sent"));
    }

    @PostMapping("/invitations/{id}/accept")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Void> accept(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        service.accept(user.getId(), id);
        return ApiResponse.success("Invitation accepted");
    }

    @DeleteMapping("/connections/{id}")
    public ApiResponse<Void> remove(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        service.removeConnection(user.getId(), id);
        return ApiResponse.success("Connection removed");
    }

    @GetMapping("/connections")
    public ApiResponse<PageResponse<HomeworkViews.Connection>> connections(@AuthenticationPrincipal UserPrincipal user,
                            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        boolean teacher = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_TEACHER") || a.getAuthority().equals("ROLE_ADMIN"));
        return ApiResponse.success("Connections retrieved", service.connections(user.getId(), teacher, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ResponseEntity<ApiResponse<HomeworkViews.Detail>> create(@AuthenticationPrincipal UserPrincipal user,
                                                @Valid @RequestBody HomeworkRequests.Create request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Homework assigned", service.create(user.getId(), request)));
    }

    @GetMapping
    public ApiResponse<PageResponse<HomeworkViews.Summary>> list(@AuthenticationPrincipal UserPrincipal user,
                            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        boolean teacher = user.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_TEACHER") || a.getAuthority().equals("ROLE_ADMIN"));
        return ApiResponse.success("Homework retrieved", service.list(user.getId(), teacher, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<HomeworkViews.Detail> get(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return ApiResponse.success("Homework retrieved", service.get(user.getId(), id));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<HomeworkViews.Detail> submit(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
                                                    @Valid @RequestBody HomeworkRequests.Submit request) {
        return ApiResponse.success("Homework submitted", service.submit(user.getId(), id, request));
    }

    @PutMapping("/{id}/feedback")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ApiResponse<HomeworkViews.Detail> feedback(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
                                                      @Valid @RequestBody HomeworkRequests.Feedback request) {
        return ApiResponse.success("Feedback saved", service.feedback(user.getId(), id, request.text()));
    }
}
