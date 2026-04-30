package com.company.enrollment.classes.repository;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassRepository extends JpaRepository<Classes, Long> {
    // 상태값 리스트 기준 강의 조회
    List<Classes> findByStatusIn(List<ClassStatus> statuses);
}
