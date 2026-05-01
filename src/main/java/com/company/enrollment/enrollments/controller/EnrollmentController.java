package com.company.enrollment.enrollments.controller;

import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/enrollments")
public class EnrollmentController {
    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    // 수강 신청
    @PostMapping
    public ResponseEntity<Long> create(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody EnrollmentCreateRequest enrollmentCreateRequest
    ) {
        Long enrollmentId = enrollmentService.createEnrollment(userId, enrollmentCreateRequest);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(enrollmentId);
    }

    // 결제 확정

    // 수강 취소

    // 내 수강 신청 목록 조회
}
