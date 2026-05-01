package com.company.enrollment.classes.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClassQueryService {
    private final ClassRepository classRepository;

    public ClassQueryService(ClassRepository classRepository) {
        this.classRepository = classRepository;
    }

    // 강의 존재 여부 확인
    @Transactional
    public Classes check(Long classId) {
        return classRepository.findById(classId)
                .orElseThrow(() -> new CustomException(ErrorCode.CLASS_NOT_FOUND));
    }

    // 강의 존재 여부 확인 + Lock
    @Transactional
    public Classes checkWithLock(Long classId) {
        return classRepository.findByIdForUpdate(classId)
                .orElseThrow(() -> new CustomException(ErrorCode.CLASS_NOT_FOUND));
    }
}
