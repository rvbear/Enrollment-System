package com.company.enrollment.classes.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
import com.company.enrollment.classes.dto.out.ClassGetDetailResponse;
import com.company.enrollment.classes.dto.out.ClassGetResponse;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.service.EnrollmentQueryService;
import com.company.enrollment.global.base.PageResponse;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserQueryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClassService {
    private final ClassRepository classRepository;
    private final ClassQueryService classQueryService;
    private final UserQueryService userQueryService;
    private final EnrollmentQueryService enrollmentQueryService;

    public ClassService(
            ClassRepository classRepository,
            ClassQueryService classQueryService,
            UserQueryService userQueryService,
            EnrollmentQueryService enrollmentQueryService
    ) {
        this.classRepository = classRepository;
        this.classQueryService = classQueryService;
        this.userQueryService = userQueryService;
        this.enrollmentQueryService = enrollmentQueryService;
    }

    // 강의 생성
    @Transactional
    public Long create(Long userId, ClassCreateRequest classCreateRequest) {
        // 올바른 유저인지 확인
        Users user = userQueryService.check(userId);

        // 강사가 아닌 경우 강의 생성 불가능
        if (user.getRole() != UserRole.CREATOR) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 강의 생성
        Classes classes = classRepository.save(Classes.from(user, classCreateRequest));

        return classes.getId();
    }

    // 강의 상태 변경
    @Transactional
    public Long updateStatus(Long userId, ClassStatusUpdateRequest classStatusUpdateRequest) {
        // 올바른 유저인지 확인
        Users user = userQueryService.check(userId);

        // 강사가 아닌 경우 강의 상태 수정 불가능
        if (user.getRole() != UserRole.CREATOR) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 강의 존재하지 않을 경우 강의 상태 수정 불가능
        Classes classes = classRepository.findById(classStatusUpdateRequest.getClassId())
                .orElseThrow(() -> new CustomException(ErrorCode.CLASS_NOT_FOUND));

        // 강의를 생성한 강사가 아닌 경우 강의 상태 수정 불가능
        if (!classes.getUser().getId().equals(user.getId())) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // DRAFT -> OPEN -> FULL -> CLOSED 의 방향으로 수정이 아닌 경우 강의 상태 수정 불가능
        ClassStatus requestStatus = classStatusUpdateRequest.getStatus();
        int nowStatusNum = classes.getStatus().getNum();

        if (nowStatusNum + 1 != requestStatus.getNum()) {
            throw new CustomException(ErrorCode.INVALID_CLASS_STATUS_CHANGE);
        }

        // 강의 상태 수정
        classes.updateStatus(requestStatus);

        return classes.getId();
    }

    // 강의 목록 조회
    @Transactional(readOnly = true)
    public PageResponse<ClassGetResponse> get(
            Long userId,
            List<ClassStatus> filter,
            Pageable pageable
    ) {
        // 유저 검증
        userQueryService.check(userId);

        // 필터 검증
        if (filter != null && filter.contains(null)) {
            throw new CustomException(ErrorCode.INVALID_CLASS_STATUS);
        }

        // 기본 정렬
        Pageable effectivePageable = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "startDate")
        );

        // 기본 필터 정책
        List<ClassStatus> effectiveFilter =
                (filter == null || filter.isEmpty())
                        ? List.of(ClassStatus.DRAFT, ClassStatus.OPEN, ClassStatus.FULL, ClassStatus.CLOSED)
                        : filter;

        Page<Classes> classesPage =
                classRepository.findByStatusIn(effectiveFilter, effectivePageable);

        return PageResponse.from(
                classesPage.map(ClassGetResponse::from)
        );
    }

    // 강의 상세 조회
    @Transactional(readOnly = true)
    public ClassGetDetailResponse getDetail(Long userId, Long classId) {
        // 올바른 유저인지 확인
        Users users = userQueryService.check(userId);

        // 강의 존재하지 않을 경우 강의 상세 조회 불가능
        Classes classes = classQueryService.check(classId);

        // 현재 신청인원 계산
        int currentNum = enrollmentQueryService.getCountByClassesIdAndStatusIn(
                classes.getId(),
                List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED)
        );

        // 계산한 신청인원 기입
        return ClassGetDetailResponse.from(users, classes, currentNum);
    }
}
