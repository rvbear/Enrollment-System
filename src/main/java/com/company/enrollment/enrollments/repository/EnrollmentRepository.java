package com.company.enrollment.enrollments.repository;

import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollments, Long> {
    int countByClassesIdAndStatusIn(Long classId, List<EnrollmentStatus> statuses);

    boolean existsByUserIdAndClassesIdAndStatusIn(Long userId, Long classId, List<EnrollmentStatus> statuses);

    int countByUserIdAndClassesIdAndAppliedAtAfter(Long userId, Long classId, LocalDateTime dateTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollments e where e.id = :enrollmentId")
    Optional<Enrollments> findByIdForUpdate(@Param("enrollmentId") Long enrollmentId);

    Optional<Enrollments> findFirstByClassesIdAndStatusOrderByAppliedAtAsc(Long classId, EnrollmentStatus status);

    Page<Enrollments> findByUserId(Long userId, Pageable pageable);

    List<Enrollments> findAllByClassesUserIdAndStatus(Long userId, EnrollmentStatus status);
}
