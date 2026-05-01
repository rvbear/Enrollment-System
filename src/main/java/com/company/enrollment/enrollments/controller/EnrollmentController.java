package com.company.enrollment.enrollments.controller;

import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByClassResponse;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByUserResponse;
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

    // 유저별 수강 신청 목록 조회
    @GetMapping("/users")
    public ResponseEntity<List<EnrollmentGetByUserResponse>> getEnrollmentsByUser(
            @RequestHeader("X-USER-ID") Long userId
    ) {
        List<EnrollmentGetByUserResponse> getResponseList = enrollmentService.getEnrollmentsByUser(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(getResponseList);
    }

    // 강의별 수강생 목록 조회
    @GetMapping("/classes")
    public ResponseEntity<List<EnrollmentGetByClassResponse>> getEnrollmentsByClass(
            @RequestHeader("X-USER-ID") Long userId
    ) {
        List<EnrollmentGetByClassResponse> getResponseList = enrollmentService.getEnrollmentsByClass(userId);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(getResponseList);
    }
}
