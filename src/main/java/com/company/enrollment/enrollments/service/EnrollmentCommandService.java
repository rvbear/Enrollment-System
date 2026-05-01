package com.company.enrollment.enrollments.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EnrollmentCommandService {
    private final EnrollmentRepository enrollmentRepository;

    public EnrollmentCommandService(
            EnrollmentRepository enrollmentRepository
    ) {
        this.enrollmentRepository = enrollmentRepository;
    }

    // WAITING → PENDING 승격
    @Transactional
    public void promoteNextWaitingUser(Classes classes) {

        // 시작 후 승격 불가
        if (!LocalDate.now().isBefore(classes.getStartDate())) {
            return;
        }

        int activeCount =
                enrollmentRepository.countByClassesIdAndStatusIn(
                        classes.getId(),
                        List.of(
                                EnrollmentStatus.PENDING,
                                EnrollmentStatus.CONFIRMED
                        )
                );

        // 자리 없음
        if (activeCount >= classes.getCapacity()) {
            return;
        }

        enrollmentRepository
                .findFirstByClassesIdAndStatusOrderByAppliedAtAsc(
                        classes.getId(),
                        EnrollmentStatus.WAITING
                )
                .ifPresent(waiting -> {

                    // WAITING → PENDING
                    waiting.apply();

                    // 좌석 생겼으므로 OPEN
                    classes.updateStatus(ClassStatus.OPEN);

                    // TODO: 알림
                });
    }
}
