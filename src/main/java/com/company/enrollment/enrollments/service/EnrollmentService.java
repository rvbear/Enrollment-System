package com.company.enrollment.enrollments.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.service.ClassCommandService;
import com.company.enrollment.classes.service.ClassQueryService;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByClassResponse;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByUserResponse;
import com.company.enrollment.enrollments.repository.EnrollmentRepository;
import com.company.enrollment.global.base.PageResponse;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserQueryService;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EnrollmentService {
    private final EnrollmentRepository enrollmentRepository;
    private final UserQueryService userQueryService;
    private final ClassQueryService classQueryService;
    private final ClassCommandService classCommandService;
    private final EnrollmentQueryService enrollmentQueryService;
    private final EnrollmentCommandService enrollmentCommandService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            UserQueryService userQueryService,
            ClassQueryService classQueryService,
            ClassCommandService classCommandService,
            EnrollmentQueryService enrollmentQueryService, EnrollmentCommandService enrollmentCommandService) {
        this.enrollmentRepository = enrollmentRepository;
        this.userQueryService = userQueryService;
        this.classQueryService = classQueryService;
        this.classCommandService = classCommandService;
        this.enrollmentQueryService = enrollmentQueryService;
        this.enrollmentCommandService = enrollmentCommandService;
    }

    // 수강신청
    @Transactional
    public Long createEnrollment(Long userId, EnrollmentCreateRequest enrollmentCreateRequest) {

        // 올바른 유저인지 확인
        Users user = userQueryService.check(userId);

        // 학생만 가능
        if (user.getRole() != UserRole.CLASSMATE) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 강의 조회 + 락
        Classes classes = classQueryService.checkWithLock(
                enrollmentCreateRequest.getClassId()
        );

        // 시작된 강의 신청 불가
        if (!LocalDate.now().isBefore(classes.getStartDate())) {
            throw new CustomException(ErrorCode.CLASS_NOT_APPLY);
        }

        // DRAFT / CLOSED 불가
        if (classes.getStatus() == ClassStatus.DRAFT
                || classes.getStatus() == ClassStatus.CLOSED) {
            throw new CustomException(ErrorCode.CLASS_NOT_APPLY);
        }

        // 중복 신청 방지
        if (enrollmentRepository.existsByUserIdAndClassesIdAndStatusIn(
                userId,
                classes.getId(),
                List.of(
                        EnrollmentStatus.PENDING,
                        EnrollmentStatus.CONFIRMED,
                        EnrollmentStatus.WAITING
                )
        )) {
            throw new CustomException(ErrorCode.ALREADY_ENROLLED);
        }

        // 하루 3회 제한
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        int dailyAttemptCount =
                enrollmentRepository.countByUserIdAndClassesIdAndAppliedAtAfter(
                        userId,
                        classes.getId(),
                        todayStart
                );

        if (dailyAttemptCount >= 3) {
            throw new CustomException(
                    ErrorCode.ENROLLMENT_ATTEMPT_LIMIT_EXCEEDED
            );
        }

        // 실제 좌석 점유 수
        int activeCount =
                enrollmentRepository.countByClassesIdAndStatusIn(
                        classes.getId(),
                        List.of(
                                EnrollmentStatus.PENDING,
                                EnrollmentStatus.CONFIRMED
                        )
                );

        // FULL이면 WAITING 처리
        if (classes.getStatus() == ClassStatus.FULL
                || activeCount >= classes.getCapacity()) {

            int waitingCount =
                    enrollmentQueryService.getCountByClassesIdAndStatusIn(
                            classes.getId(),
                            List.of(EnrollmentStatus.WAITING)
                    );

            int maxWaitingCount =
                    Math.min(classes.getCapacity() * 3, 100);

            // 현재 대기 수가 최대 대기 가능 수보다 크거나 같을 경우 대기 불가능
            if (waitingCount >= maxWaitingCount) {
                throw new CustomException(ErrorCode.WAIT_QUEUE_FULL);
            }

            Enrollments waitingEnrollment;

            waitingEnrollment = enrollmentRepository.save(
                    Enrollments.from(
                            user,
                            classes,
                            EnrollmentStatus.WAITING
                    )
            );

            // FULL 유지
            if (classes.getStatus() != ClassStatus.FULL) {
                classes.updateStatus(ClassStatus.FULL);
            }

            return waitingEnrollment.getId();
        }

        // OPEN 상태면 PENDING
        Enrollments enrollment =
                enrollmentRepository.save(
                        Enrollments.from(
                                user,
                                classes,
                                EnrollmentStatus.PENDING
                        )
                );

        // 마지막 자리면 FULL
        if (activeCount + 1 >= classes.getCapacity()) {
            classes.updateStatus(ClassStatus.FULL);
        }

        return enrollment.getId();
    }

    // 결제 확정
    @Transactional
    public Long confirmEnrollment(Long userId, Long enrollmentId) {
        // 올바른 유저인지 확인
        userQueryService.check(userId);

        // 수강 신청 내역이 없을 경우 결제 불가능
        Enrollments enrollment =
                enrollmentRepository.findByIdForUpdate(enrollmentId)
                        .orElseThrow(() ->
                                new CustomException(
                                        ErrorCode.ENROLLMENT_NOT_FOUND
                                ));

        // 결제 요청자와 수강 신청자가 동일하지 않을 경우 결제 불가능
        if (!enrollment.getUser().getId().equals(userId)) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // WAITING은 결제 불가
        if (enrollment.getStatus() == EnrollmentStatus.WAITING) {
            throw new CustomException(ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM);
        }

        // PENDING만 가능
        if (enrollment.getStatus() != EnrollmentStatus.PENDING) {
            throw new CustomException(
                    ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM
            );
        }

        Classes classes =
                classQueryService.checkWithLock(
                        enrollment.getClasses().getId()
                );

        // 시작 후 결제 불가
        if (!LocalDate.now().isBefore(classes.getStartDate())) {
            enrollment.cancel();
            throw new CustomException(ErrorCode.ALREADY_CANCELED);
        }

        // 결제 기한인 하루를 초과해서 요청할 경우 취소 상태로 전환
        if (enrollment.getAppliedAt()
                .plusDays(1)
                .isBefore(LocalDateTime.now())) {

            enrollment.cancel();

            // 강의 상태 재계산
            classCommandService.recalculateClassStatus(classes);

            // WAITING → PENDING 승격
            enrollmentCommandService.promoteNextWaitingUser(classes);

            throw new CustomException(
                    ErrorCode.ALREADY_CANCELED
            );
        }

        // TODO: 실제 결제 로직

        enrollment.confirm();

        // 확정 후 FULL 여부 재확인
        long activeCount =
                enrollmentRepository.countByClassesIdAndStatusIn(
                        classes.getId(),
                        List.of(
                                EnrollmentStatus.PENDING,
                                EnrollmentStatus.CONFIRMED
                        )
                );

        if (activeCount >= classes.getCapacity()) {
            classes.updateStatus(ClassStatus.FULL);
        }

        return enrollment.getId();
    }

    // 수강신청 취소
    @Transactional
    public Long cancelEnrollment(Long userId, Long enrollmentId) {
        // 올바른 유저인지 확인
        userQueryService.check(userId);

        // 수강 신청 내역이 없을 경우 취소 불가능
        Enrollments enrollment =
                enrollmentRepository.findByIdForUpdate(enrollmentId)
                        .orElseThrow(() ->
                                new CustomException(
                                        ErrorCode.ENROLLMENT_NOT_FOUND
                                ));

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

        // 대기열(WAITING)일 경우 취소 가능
        if (enrollment.getStatus() == EnrollmentStatus.WAITING) {
            enrollment.cancel();

            // 강의 상태 재계산
            classCommandService.recalculateClassStatus(classes);

            return enrollment.getId();
        }

        // 결제 전(PENDING)일 경우 취소 가능
        if (enrollment.getStatus() == EnrollmentStatus.PENDING) {
            enrollment.cancel();

            // WAITING → PENDING 승격
            enrollmentCommandService.promoteNextWaitingUser(classes);

            // 강의 상태 재계산
            classCommandService.recalculateClassStatus(classes);

            return enrollment.getId();
        }

        // 결제 후(CONFIRMED)일 경우
        if (enrollment.getStatus() == EnrollmentStatus.CONFIRMED) {
            // 강의 시작 3일 전까지
            boolean beforeThreeDays =
                    now.isBefore(classStartDateTime.minusDays(3));

            // 결제 완료 후 5일 이내
            boolean withinFiveDays =
                    enrollment.getPaidAt() != null
                            && !now.isAfter(
                            enrollment.getPaidAt().plusDays(5)
                    );

            // 둘 다 만족할 경우 취소 가능
            if (beforeThreeDays && withinFiveDays) {

                // TODO: 환불 로직

                enrollment.cancel();

                // WAITING → PENDING 승격
                enrollmentCommandService.promoteNextWaitingUser(classes);

                // 강의 상태 재계산
                classCommandService.recalculateClassStatus(classes);

                return enrollment.getId();
            }
        }

        // 그 외에는 취소 불가능
        throw new CustomException(ErrorCode.CANCEL_PERIOD_EXPIRED);
    }

    // 유저별 수강신청 목록 조회
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentGetByUserResponse> getEnrollmentsByUser(
            Long userId,
            Pageable pageable
    ) {
        // 올바른 유저인지 확인
        userQueryService.check(userId);

        // 기본 정렬 보장
        Pageable effectivePageable = pageable.getSort().isSorted()
                ? pageable
                : PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "appliedAt")
        );

        Page<Enrollments> enrollments =
                enrollmentRepository.findByUserId(userId, effectivePageable);

        return PageResponse.from(
                enrollments.map(EnrollmentGetByUserResponse::from)
        );
    }

    // 강의별 수강생 목록 조회
    @Transactional(readOnly = true)
    public List<EnrollmentGetByClassResponse> getEnrollmentsByClass(Long userId) {

        // 유저 검증
        Users user = userQueryService.check(userId);

        // 강사만 접근 가능
        if (user.getRole() != UserRole.CREATOR) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 강의 + 수강생 조회 (CONFIRMED만)
        List<Enrollments> enrollments =
                enrollmentRepository.findAllByClassesUserIdAndStatus(
                        userId,
                        EnrollmentStatus.CONFIRMED
                );

        // classId 기준 그룹핑 → DTO 변환
        return enrollments.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getClasses().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ))
                .values()
                .stream()
                .map(EnrollmentGetByClassResponse::from)
                .toList();
    }
}
