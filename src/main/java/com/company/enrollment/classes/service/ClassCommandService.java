package com.company.enrollment.classes.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.service.EnrollmentQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ClassCommandService {
    private final EnrollmentQueryService enrollmentQueryService;

    public ClassCommandService(EnrollmentQueryService enrollmentQueryService) {
        this.enrollmentQueryService = enrollmentQueryService;
    }

    // 모집 마감된 강의 재오픈
    public void reopenClassIfNeeded(Classes classes) {
        long enrolledCount = enrollmentQueryService.getCountByClassesIdAndStatusIn(
                classes.getId(),
                List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED)
        );

        if (classes.getStatus() == ClassStatus.CLOSED
                && enrolledCount < classes.getCapacity()) {
            classes.updateStatus(ClassStatus.OPEN);
        }
    }

    // Class 상태 재계산 공통 메서드
    @Transactional
    public void recalculateClassStatus(Classes classes) {
        // 시작 후 CLOSED
        if (!LocalDate.now().isBefore(classes.getStartDate())) {
            classes.updateStatus(ClassStatus.CLOSED);
            return;
        }

        long activeCount =
                enrollmentQueryService.getCountByClassesIdAndStatusIn(
                        classes.getId(),
                        List.of(
                                EnrollmentStatus.PENDING,
                                EnrollmentStatus.CONFIRMED
                        )
                );

        int waitingCount =
                enrollmentQueryService.getCountByClassesIdAndStatusIn(
                        classes.getId(),
                        List.of(EnrollmentStatus.WAITING)
                );

        if (activeCount >= classes.getCapacity()) {
            classes.updateStatus(ClassStatus.FULL);
            return;
        }

        // 좌석 있고 모집 가능
        if (waitingCount >= 0) {
            classes.updateStatus(ClassStatus.OPEN);
        }
    }
}
