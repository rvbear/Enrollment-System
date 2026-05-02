package com.company.enrollment.classes.repository;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassRepository extends JpaRepository<Classes, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Classes c where c.id = :classId")
    Optional<Classes> findByIdForUpdate(@Param("classId") Long classId);

    Page<Classes> findByStatusIn(List<ClassStatus> statuses, Pageable pageable);
}
