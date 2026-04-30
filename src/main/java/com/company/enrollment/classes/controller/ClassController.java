package com.company.enrollment.classes.controller;

import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
import com.company.enrollment.classes.service.ClassService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/classes")
public class ClassController {
    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    // 강의 생성
    @PostMapping
    public ResponseEntity<Long> create(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody ClassCreateRequest classCreateRequest) {
        Long classId = classService.create(userId, classCreateRequest);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(classId);
    }

    // 강의 상태 수정
    @PutMapping("/status")
    public ResponseEntity<Long> updateStatus(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody ClassStatusUpdateRequest classStatusUpdateRequest) {
        Long classId = classService.updateStatus(userId, classStatusUpdateRequest);

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(classId);
    }
}
