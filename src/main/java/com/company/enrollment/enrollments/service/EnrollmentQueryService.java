package com.company.enrollment.enrollments.service;

import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EnrollmentQueryService {
    private final EnrollmentRepository enrollmentRepository;

    public EnrollmentQueryService(EnrollmentRepository enrollmentRepository) {
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public int getCountByClassesIdAndStatusIn(Long classId, List<EnrollmentStatus> statuses) {
        return enrollmentRepository.countByClassesIdAndStatusIn(classId, statuses);
    }
}
