package com.company.enrollment.enrollments.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.service.ClassQueryService;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.repository.EnrollmentRepository;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserQueryService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepository;
    private final UserQueryService userQueryService;
    private final ClassQueryService classQueryService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            UserQueryService userQueryService,
            ClassQueryService classQueryService
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.userQueryService = userQueryService;
        this.classQueryService = classQueryService;
    }

    // 수강신청
    @Transactional
    public Long createEnrollment(Long userId, EnrollmentCreateRequest enrollmentCreateRequest) {
        // 올바른 유저인지 확인
        Users user = userQueryService.check(userId);

        // 학생만 수강 신청 가능
        if (user.getRole() != UserRole.CLASSMATE) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 존재하는 강의인지 확인
        Classes classes = classQueryService.checkWithLock(enrollmentCreateRequest.getClassId());

        // 모집중인 강의인지 확인
        if (classes.getStatus() != ClassStatus.OPEN) {
            throw new CustomException(ErrorCode.CLASS_NOT_OPEN);
        }

        // 중복 신청 방지
        if (enrollmentRepository.existsByUserIdAndClassesId(userId, classes.getId())) {
            throw new CustomException(ErrorCode.ALREADY_ENROLLED);
        }

        // 정원 초과 확인
        long enrolledCount = enrollmentRepository
                .countByClassesIdAndStatusIn(
                        classes.getId(),
                        List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED)
                );

        if (enrolledCount >= classes.getCapacity()) {
            throw new CustomException(ErrorCode.CLASS_CAPACITY_FULL);
        }

        Enrollments enrollment;

        // 수강 신청 (결제 대기)
        try {
            enrollment = enrollmentRepository.save(
                    Enrollments.from(user, classes, EnrollmentStatus.PENDING)
            );
        } catch (DataIntegrityViolationException e) {
            throw new CustomException(ErrorCode.ALREADY_ENROLLED);
        }

        // 정원이 다 찼을 경우 강의 모집 마감 상태로 변경
        if (enrolledCount + 1 == classes.getCapacity()) {
            classes.updateStatus(ClassStatus.CLOSED);
        }

        return enrollment.getId();
    }
}
