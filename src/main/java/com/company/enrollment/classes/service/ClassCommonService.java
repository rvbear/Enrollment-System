package com.company.enrollment.classes.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.service.EnrollmentQueryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClassCommonService {
    private final EnrollmentQueryService enrollmentQueryService;

    public ClassCommonService(EnrollmentQueryService enrollmentQueryService) {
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
}
