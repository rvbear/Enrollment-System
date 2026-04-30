package com.company.enrollment.classes.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class ClassService {
    private final ClassRepository classRepository;
    private final UserService userService;

    public ClassService(ClassRepository classRepository, UserService userService) {
        this.classRepository = classRepository;
        this.userService = userService;
    }

    // 강의 생성
    @Transactional
    public Long create(Long userId, ClassCreateRequest classCreateRequest) {
        Users user = userService.checkRole(userId);

        // 강사가 아닌 경우 강의 생성 불가능
        if (user.getRole() != UserRole.CREATOR) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 강의 생성
        Classes classes = classRepository.save(Classes.from(user, classCreateRequest));

        return classes.getId();
    }

    // 강의 상태 변경
    @Transactional
    public Long updateStatus(Long userId, ClassStatusUpdateRequest classStatusUpdateRequest) {
        Users user = userService.checkRole(userId);

        // 강사가 아닌 경우 강의 상태 수정 불가능
        if (user.getRole() != UserRole.CREATOR) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // 강의 존재하지 않을 경우 강의 상태 수정 불가능
        Classes classes = classRepository.findById(classStatusUpdateRequest.getClassId())
                .orElseThrow(() -> new CustomException(ErrorCode.CLASS_NOT_FOUND));

        // 강의를 생성한 강사가 아닌 경우 강의 상태 수정 불가능
        if (!classes.getUser().getId().equals(user.getId())) {
            throw new CustomException(ErrorCode.ACCESS_DENIED);
        }

        // DRAFT -> OPEN -> CLOSED 순서의 수정이 아닌 경우 강의 상태 수정 불가능
        int nextStatusNum = classes.getStatus().getNum() + 1;
        ClassStatus requestStatus = classStatusUpdateRequest.getStatus();

        if (nextStatusNum != requestStatus.getNum()) {
            throw new CustomException(ErrorCode.INVALID_CLASS_STATUS_CHANGE);
        }

        // 강의 상태 수정
        classes.updateStatus(classStatusUpdateRequest.getStatus());

        return classes.getId();
    }
}
