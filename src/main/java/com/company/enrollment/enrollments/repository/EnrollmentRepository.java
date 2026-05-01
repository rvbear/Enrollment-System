package com.company.enrollment.enrollments.repository;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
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
    boolean existsByUserIdAndClassesId(Long userId, Long classId);

    int countByClassesIdAndStatusIn(Long classId, List<EnrollmentStatus> statuses);

    boolean existsByUserIdAndClassesIdAndStatusIn(Long userId, Long classId, List<EnrollmentStatus> statuses);

    int countByUserIdAndClassesIdAndAppliedAtAfter(Long userId, Long classId, LocalDateTime dateTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Enrollments e where e.id = :enrollmentId")
    Optional<Enrollments> findByIdForUpdate(@Param("enrollmentId") Long enrollmentId);

    Optional<Enrollments> findFirstByClassesIdAndStatusOrderByAppliedAtAsc(Long classId, EnrollmentStatus status);

    List<Enrollments> findAllByUserIdOrderByAppliedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"classes", "user"})
    List<Enrollments> findAllByClassesUserIdAndStatusOrderByAppliedAtDesc(
            Long userId,
            EnrollmentStatus status
    );
}
