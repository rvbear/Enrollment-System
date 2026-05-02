package com.company.enrollment.enrollments.controller;

import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByClassResponse;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByUserResponse;
import com.company.enrollment.enrollments.service.EnrollmentService;
import com.company.enrollment.global.base.ApiResponse;
import com.company.enrollment.global.base.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/enrollments")
public class EnrollmentController {
    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    // 수강 신청
    @PostMapping
    public ResponseEntity<ApiResponse<Long>> create(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody EnrollmentCreateRequest enrollmentCreateRequest
    ) {
        Long enrollmentId = enrollmentService.createEnrollment(userId, enrollmentCreateRequest);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(enrollmentId));
    }

    // 결제 확정
    @PostMapping("/{enrollmentId}/confirm")
    public ResponseEntity<ApiResponse<Long>> confirmEnrollment(
            @RequestHeader("X-USER-ID") Long userId,
            @PathVariable("enrollmentId") Long enrollmentId
    ) {
        Long confirmedEnrollmentId = enrollmentService.confirmEnrollment(userId, enrollmentId);

        return ResponseEntity.ok(
                    ApiResponse.success(confirmedEnrollmentId)
        );
    }

    // 수강 취소
    @PostMapping("/{enrollmentId}/cancel")
    public ResponseEntity<ApiResponse<Long>> cancelEnrollment(
            @RequestHeader("X-USER-ID") Long userId,
            @PathVariable("enrollmentId") Long enrollmentId
    ) {
        Long canceledEnrollmentId = enrollmentService.cancelEnrollment(userId, enrollmentId);

        return ResponseEntity.ok(
                    ApiResponse.success(canceledEnrollmentId)
        );
    }

    // 유저별 수강 신청 목록 조회
    @GetMapping("/my")
    public ResponseEntity<ApiResponse<PageResponse<EnrollmentGetByUserResponse>>> getEnrollmentsByUser(
            @RequestHeader("X-USER-ID") Long userId,
            @PageableDefault(
                    size = 10,
                    sort = "appliedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        PageResponse<EnrollmentGetByUserResponse> enrollmentList = enrollmentService.getEnrollmentsByUser(userId, pageable);

        return ResponseEntity.ok(
                        ApiResponse.success(enrollmentList)
        );
    }

    // 강의별 수강생 목록 조회
    @GetMapping("/classes")
    public ResponseEntity<ApiResponse<List<EnrollmentGetByClassResponse>>> getEnrollmentsByClass(
            @RequestHeader("X-USER-ID") Long userId
    ) {
        List<EnrollmentGetByClassResponse> enrollmentList = enrollmentService.getEnrollmentsByClass(userId);

        return ResponseEntity.ok(
                    ApiResponse.success(enrollmentList)
        );
    }
}
