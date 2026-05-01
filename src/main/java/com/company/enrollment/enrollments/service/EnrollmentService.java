package com.company.enrollment.enrollments.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.service.ClassCommonService;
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

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepository;
    private final UserQueryService userQueryService;
    private final ClassQueryService classQueryService;
    private final ClassCommonService classCommonService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            UserQueryService userQueryService,
            ClassQueryService classQueryService,
            ClassCommonService classCommonService
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.userQueryService = userQueryService;
        this.classQueryService = classQueryService;
        this.classCommonService = classCommonService;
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

    // 결제 확정
    @Transactional
    public Long confirmEnrollment(Long userId, Long enrollmentId) {
        // 올바른 유저인지 확인
        userQueryService.check(userId);

        // 수강 신청 내역이 없을 경우 결제 불가능
        Enrollments enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new CustomException(ErrorCode.ENROLLMENT_NOT_FOUND));

        // 결제 요청자와 수강 신청자가 동일하지 않을 경우 결제 불가능
        if (!enrollment.getUser().getId().equals(userId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 이미 결제 했거나 취소했을 경우 결제 불가능
        if (enrollment.getStatus() != EnrollmentStatus.PENDING) {
            throw new CustomException(ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM);
        }

        // TODO: 결제 로직 구성

        // 결제 완료 후 결제 상태 변경
        enrollment.confirm();

        return enrollment.getId();
    }

    // 수강신청 취소
    @Transactional
    public Long cancelEnrollment(Long userId, Long enrollmentId) {
        // 올바른 유저인지 확인
        userQueryService.check(userId);

        // 수강 신청 내역이 없을 경우 취소 불가능
        Enrollments enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new CustomException(ErrorCode.ENROLLMENT_NOT_FOUND));

        // 결제 요청자와 수강 신청자가 동일하지 않을 경우 취소 불가능
        if (!enrollment.getUser().getId().equals(userId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 이미 취소된 신청 내역일 경우 에러 반환
        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            throw new CustomException(ErrorCode.ALREADY_CANCELED);
        }

        Classes classes = enrollment.getClasses();

        LocalDateTime now = LocalDateTime.now();

        // startDate가 LocalDate이므로 시간 비교를 위해 자정 기준으로 변환
        LocalDateTime classStartDateTime = classes.getStartDate().atStartOfDay();

        // 결제 전(PENDING)일 경우 취소 가능
        if (enrollment.getStatus() == EnrollmentStatus.PENDING) {
            enrollment.cancel();

            // 정원 마감으로 CLOSED 상태였고 취소로 여석이 생기면 OPEN 복구
            classCommonService.reopenClassIfNeeded(classes);

            return enrollment.getId();
        }

        // 결제 후(CONFIRMED)일 경우
        if (enrollment.getStatus() == EnrollmentStatus.CONFIRMED) {

            // 강의 시작 3일 전까지
            boolean beforeThreeDays = now.isBefore(classStartDateTime.minusDays(3));

            // 결제 완료 후 5일 이내
            boolean withinFiveDays = enrollment.getPaidAt() != null
                    && !now.isAfter(enrollment.getPaidAt().plusDays(5));

            // 둘 다 만족할 경우 취소 가능
            if (beforeThreeDays && withinFiveDays) {
                // TODO: 결제 취소 로직 구성

                enrollment.cancel();

                // 정원 마감으로 CLOSED 상태였고 취소로 여석이 생기면 OPEN 복구
                classCommonService.reopenClassIfNeeded(classes);

                return enrollment.getId();
            }
        }

        // 그 외에는 취소 불가능
        throw new CustomException(ErrorCode.CANCEL_PERIOD_EXPIRED);
    }
}
