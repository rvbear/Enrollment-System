package com.company.enrollment.classes.controller;

import com.company.enrollment.classes.dto.in.ClassCreateRequest;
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
    public ResponseEntity create(@RequestHeader Long userId, @RequestBody ClassCreateRequest classCreateRequest) {
        Long classId = classService.create(userId, classCreateRequest);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(classId);
    }
}
