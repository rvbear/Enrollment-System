package com.company.enrollment.services;

import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.repository.UserRepository;
import com.company.enrollment.users.service.UserQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserQueryServiceTest {
    @InjectMocks
    private UserQueryService userQueryService;

    @Mock
    private UserRepository userRepository;

    @Test
    @DisplayName("존재하는 유저일 경우 유저 정보를 반환한다")
    void 존재하는_유저일_경우_유저를_반환한다() {
        // given
        Users user = Users.builder()
                .id(1L)
                .email("user@mail.com")
                .password("password")
                .role(UserRole.CLASSMATE)
                .build();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        // when
        Users result = userQueryService.check(1L);

        // then
        verify(userRepository, times(1)).findById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getEmail()).isEqualTo("user@mail.com");
        assertThat(result.getRole()).isEqualTo(UserRole.CLASSMATE);
    }

    @Test
    @DisplayName("존재하지 않는 유저일 경우 예외가 발생한다")
    void 존재하지_않는_유저일_경우_예외가_발생한다() {
        // given
        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userQueryService.check(999L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        verify(userRepository, times(1)).findById(999L);
    }
}
