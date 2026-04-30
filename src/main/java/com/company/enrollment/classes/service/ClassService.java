package com.company.enrollment.classes.service;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserService;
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
    public Long create(Long userId, ClassCreateRequest classCreateRequest) {
        Users user = userService.checkRole(userId);

        if (user.getRole() == UserRole.CLASSMATE) {
            throw new CustomException(ErrorCode.FORBIDDEN_CLASS_CREATION);
        }

        Classes classes = classRepository.save(Classes.from(user, classCreateRequest));

        return classes.getId();
    }
}
