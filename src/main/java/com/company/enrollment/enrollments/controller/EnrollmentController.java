package com.company.enrollment.enrollments.controller;

import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetResponse;
import com.company.enrollment.enrollments.service.EnrollmentService;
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
    @PostMapping("/{enrollmentId}/confirm")
    public ResponseEntity<Long> confirmEnrollment(
            @RequestHeader("X-USER-ID") Long userId,
            @PathVariable("enrollmentId") Long enrollmentId
    ) {
        Long confirmedEnrollmentId = enrollmentService.confirmEnrollment(userId, enrollmentId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(confirmedEnrollmentId);
    }

    // 수강 취소
    @PostMapping("/{enrollmentId}/cancel")
    public ResponseEntity<Long> cancelEnrollment(
            @RequestHeader("X-USER-ID") Long userId,
            @PathVariable("enrollmentId") Long enrollmentId
    ) {
        Long canceledEnrollmentId = enrollmentService.cancelEnrollment(userId, enrollmentId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(canceledEnrollmentId);
    }

    // 내 수강 신청 목록 조회
    @GetMapping
    public ResponseEntity<List<EnrollmentGetResponse>> getEnrollments(
            @RequestHeader("X-USER-ID") Long userId
    ) {
        List<EnrollmentGetResponse> getResponseList = enrollmentService.getEnrollments(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(getResponseList);
    }
}
