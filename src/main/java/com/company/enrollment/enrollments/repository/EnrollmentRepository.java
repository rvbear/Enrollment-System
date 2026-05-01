package com.company.enrollment.enrollments.repository;

import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollments, Long> {
    boolean existsByUserIdAndClassesId(Long userId, Long classId);

    int countByClassesIdAndStatusIn(Long classId, List<EnrollmentStatus> statuses);
}
