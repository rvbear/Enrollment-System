package com.company.enrollment.classes;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.classes.service.ClassService;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ClassServiceTest {

    @InjectMocks
    private ClassService classService;

    @Mock
    private ClassRepository classRepository;

    @Mock
    private UserService userService;

    @Test
    @DisplayName("강사가 강의 생성을 요청할 경우 강의가 생성된다")
    void 강사가_강의를_생성한다() {
        // given
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        ClassCreateRequest classCreateRequest = ClassCreateRequest.builder()
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .build();

        // 실제 서비스는 userRepository가 아니라 userService.checkRole() 호출
        when(userService.checkRole(1L))
                .thenReturn(creator);

        when(classRepository.save(any(Classes.class)))
                .thenAnswer(invocation -> {
                    Classes savedClass = invocation.getArgument(0);
                    ReflectionTestUtils.setField(savedClass, "id", 1L);
                    return savedClass;
                });

        // when
        Long id = classService.create(1L, classCreateRequest);

        // then
        verify(userService, times(1)).checkRole(1L);
        verify(classRepository, times(1)).save(any(Classes.class));

        assertThat(id).isEqualTo(1L);
    }

    @Test
    @DisplayName("학생이 강의 생성을 요청할 경우 예외가 발생한다")
    void 학생은_강의를_생성할_수_없다() {
        // given
        Users classmate = Users.builder()
                .id(2L)
                .email("student@mail.com")
                .password("password")
                .role(UserRole.CLASSMATE)
                .build();

        ClassCreateRequest classCreateRequest = ClassCreateRequest.builder()
                .title("Forbidden Class")
                .description("Should Fail")
                .price(5000)
                .capacity(5)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(5))
                .build();

        when(userService.checkRole(2L))
                .thenReturn(classmate);

        // when & then
        assertThatThrownBy(() -> classService.create(2L, classCreateRequest))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN_CLASS_CREATION);

        verify(classRepository, never()).save(any(Classes.class));
    }

    @Test
    @DisplayName("강사가 강의 상태 변경을 요청할 경우 강의 상태가 변경된다")
    void 강사가_강의_상태를_변경한다() {
        // given
        // 강사

        // when
        // 강사가 강의 상태 변경을 요청

        // then
        // 강의 상태가 변경됨
    }

    @Test
    @DisplayName("학생이 강의 상태 변경을 요청할 경우 강의 상태가 변경된다")
    void 학생은_강의_상태를_변경할_수_없다() {
        // given
        // 학생

        // when
        // 학생이 강의 상태 변경을 요청

        // then
        // 강의 상태가 변경되지 않음
    }
}
