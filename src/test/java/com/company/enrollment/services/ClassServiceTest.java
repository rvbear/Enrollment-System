package com.company.enrollment.services;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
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
        // 강사
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        // 강의 생성 요청
        ClassCreateRequest classCreateRequest = ClassCreateRequest.builder()
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .build();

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
        // 학생
        Users classmate = Users.builder()
                .id(2L)
                .email("student@mail.com")
                .password("password")
                .role(UserRole.CLASSMATE)
                .build();

        // 강의 생성 요청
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
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        verify(classRepository, never()).save(any(Classes.class));
    }

    @Test
    @DisplayName("강사가 강의 상태 변경을 요청할 경우 강의 상태가 변경된다")
    void 강사가_강의_상태를_변경한다() {
        // given
        // 강사
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        // 강의
        Classes classes = Classes.builder()
                .id(1L)
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .status(ClassStatus.DRAFT)
                .user(creator)
                .build();

        // 강의 상태 수정 요청
        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(1L)
                .status(ClassStatus.OPEN)
                .build();

        when(userService.checkRole(1L))
                .thenReturn(creator);

        when(classRepository.findById(1L))
                .thenReturn(java.util.Optional.of(classes));

        // when
        Long id = classService.updateStatus(1L, classStatusUpdateRequest);

        // then
        verify(userService, times(1)).checkRole(1L);
        verify(classRepository, times(1)).findById(1L);

        assertThat(id).isEqualTo(1L);
        assertThat(classes.getStatus()).isEqualTo(ClassStatus.OPEN);
    }

    @Test
    @DisplayName("학생이 강의 상태 변경을 요청할 경우 예외가 발생한다")
    void 학생은_강의_상태를_변경할_수_없다() {
        // given
        // 강사
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        // 학생
        Users classmate = Users.builder()
                .id(2L)
                .email("student@mail.com")
                .password("password")
                .role(UserRole.CLASSMATE)
                .build();

        // 강의
        Classes classes = Classes.builder()
                .id(1L)
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .status(ClassStatus.DRAFT)
                .user(creator)
                .build();

        // 강의 수정 요청
        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(1L)
                .status(ClassStatus.OPEN)
                .build();

        when(userService.checkRole(2L))
                .thenReturn(classmate);

        // when & then
        assertThatThrownBy(() -> classService.updateStatus(2L, classStatusUpdateRequest))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCESS_DENIED);

        verify(classRepository, never()).save(any(Classes.class));
    }

    @Test
    @DisplayName("존재하지 않는 강의의 상태 변경을 요청할 경우 예외가 발생한다")
    void 존재하지_않는_강의는_상태를_변경할_수_없다() {
        // given
        // 강사
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        // 존재하지 않는 강의 상태 수정 요청
        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(999L)
                .status(ClassStatus.OPEN)
                .build();

        when(userService.checkRole(1L))
                .thenReturn(creator);

        when(classRepository.findById(999L))
                .thenReturn(java.util.Optional.empty());

        // when & then
        assertThatThrownBy(() -> classService.updateStatus(1L, classStatusUpdateRequest))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CLASS_NOT_FOUND);

        verify(classRepository, times(1)).findById(999L);
    }

    @Test
    @DisplayName("강사가 DRAFT 상태의 강의를 CLOSED로 직접 변경할 경우 예외가 발생한다")
    void DRAFT에서_CLOSED로_직접_변경할_수_없다() {
        // given
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        Classes classes = Classes.builder()
                .id(1L)
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .status(ClassStatus.DRAFT)
                .user(creator)
                .build();

        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(1L)
                .status(ClassStatus.CLOSED)
                .build();

        when(userService.checkRole(1L))
                .thenReturn(creator);

        when(classRepository.findById(1L))
                .thenReturn(java.util.Optional.of(classes));

        // when & then
        assertThatThrownBy(() -> classService.updateStatus(1L, classStatusUpdateRequest))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CLASS_STATUS_CHANGE);
    }

    @Test
    @DisplayName("강사가 OPEN 상태의 강의를 DRAFT로 변경할 경우 예외가 발생한다")
    void OPEN에서_DRAFT로_변경할_수_없다() {
        // given
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        Classes classes = Classes.builder()
                .id(1L)
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .status(ClassStatus.OPEN)
                .user(creator)
                .build();

        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(1L)
                .status(ClassStatus.DRAFT)
                .build();

        when(userService.checkRole(1L))
                .thenReturn(creator);

        when(classRepository.findById(1L))
                .thenReturn(java.util.Optional.of(classes));

        // when & then
        assertThatThrownBy(() -> classService.updateStatus(1L, classStatusUpdateRequest))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_CLASS_STATUS_CHANGE);
    }

    @Test
    @DisplayName("강사가 OPEN 상태의 강의를 CLOSED로 변경할 경우 성공한다")
    void OPEN에서_CLOSED로_변경할_수_있다() {
        // given
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        Classes classes = Classes.builder()
                .id(1L)
                .title("Open Class")
                .description("Open Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .status(ClassStatus.OPEN)
                .user(creator)
                .build();

        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(1L)
                .status(ClassStatus.CLOSED)
                .build();

        when(userService.checkRole(1L))
                .thenReturn(creator);

        when(classRepository.findById(1L))
                .thenReturn(java.util.Optional.of(classes));

        // when
        Long id = classService.updateStatus(1L, classStatusUpdateRequest);

        // then
        assertThat(id).isEqualTo(1L);
        assertThat(classes.getStatus()).isEqualTo(ClassStatus.CLOSED);
    }

    @Test
    @DisplayName("다른 강사가 강의 상태 변경을 요청할 경우 예외가 발생한다")
    void 다른_강사는_강의_상태를_변경할_수_없다() {
        // given
        // 원래 강의 생성 강사
        Users creator = Users.builder()
                .id(1L)
                .email("creator@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        // 다른 강사
        Users anotherCreator = Users.builder()
                .id(2L)
                .email("another@mail.com")
                .password("password")
                .role(UserRole.CREATOR)
                .build();

        Classes classes = Classes.builder()
                .id(1L)
                .title("Test Class")
                .description("Test Description")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .status(ClassStatus.DRAFT)
                .user(creator)
                .build();

        ClassStatusUpdateRequest classStatusUpdateRequest = ClassStatusUpdateRequest.builder()
                .classId(1L)
                .status(ClassStatus.OPEN)
                .build();

        when(userService.checkRole(2L))
                .thenReturn(anotherCreator);

        when(classRepository.findById(1L))
                .thenReturn(java.util.Optional.of(classes));

        // when & then
        assertThatThrownBy(() -> classService.updateStatus(2L, classStatusUpdateRequest))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCESS_DENIED);
    }

    @Test
    @DisplayName("강의 생성 요청 시 사용자 조회 과정에서 예외가 발생하면 생성되지 않는다")
    void 존재하지_않는_사용자는_강의를_생성할_수_없다() {
        // given
        ClassCreateRequest classCreateRequest = ClassCreateRequest.builder()
                .title("No User Class")
                .description("Should Fail")
                .price(10000)
                .capacity(10)
                .startDate(LocalDate.now().plusDays(1))
                .finishDate(LocalDate.now().plusDays(10))
                .build();

        when(userService.checkRole(999L))
                .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

        // when & then
        assertThatThrownBy(() -> classService.create(999L, classCreateRequest))
                .isInstanceOf(CustomException.class);

        verify(classRepository, never()).save(any(Classes.class));
    }
}
