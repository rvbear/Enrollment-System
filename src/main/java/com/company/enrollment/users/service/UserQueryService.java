package com.company.enrollment.users.service;

import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserQueryService {
    private final UserRepository userRepository;

    public UserQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // 유저 존재 여부 확인
    public Users check(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.ACCESS_DENIED));
    }
}
