package com.company.enrollment.classes.controller;

import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
import com.company.enrollment.classes.dto.out.ClassGetDetailResponse;
import com.company.enrollment.classes.dto.out.ClassGetResponse;
import com.company.enrollment.classes.service.ClassService;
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
@RequestMapping("/v1/classes")
public class ClassController {
    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    // 강의 생성
    @PostMapping
    public ResponseEntity<ApiResponse<Long>> create(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody ClassCreateRequest classCreateRequest) {
        Long classId = classService.create(userId, classCreateRequest);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(classId));
    }

    // 강의 상태 수정
    @PutMapping("/status")
    public ResponseEntity<ApiResponse<Long>> updateStatus(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestBody ClassStatusUpdateRequest classStatusUpdateRequest
    ) {
        Long classId = classService.updateStatus(userId, classStatusUpdateRequest);

        return ResponseEntity.ok(
                    ApiResponse.success(classId)
        );
    }

    // 강의 목록 조회
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ClassGetResponse>>> getAllClasses(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestParam("filter") List<ClassStatus> filter,
            @PageableDefault(
                    size = 10,
                    sort = "startDate",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        PageResponse<ClassGetResponse> classList = classService.get(userId, filter, pageable);

        return ResponseEntity.ok(
                ApiResponse.success(classList)
        );
    }

    // 강의 상세 조회
    @GetMapping("/detail")
    public ResponseEntity<ApiResponse<ClassGetDetailResponse>> getDetailClasses(
            @RequestHeader("X-USER-ID") Long userId,
            @RequestParam("classId") Long classId
    ) {
        ClassGetDetailResponse classDetail = classService.getDetail(userId, classId);

        return ResponseEntity.ok(
                ApiResponse.success(classDetail)
        );
    }
}
