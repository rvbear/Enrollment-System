package com.company.enrollment.services;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.service.ClassQueryService;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.repository.EnrollmentRepository;
import com.company.enrollment.enrollments.service.EnrollmentService;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EnrollmentServiceTest {

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private UserQueryService userQueryService;

    @Mock
    private ClassQueryService classQueryService;

    @Nested
    @DisplayName("수강 신청")
    class CreateEnrollment {
        @Test
        @DisplayName("학생이 모집중인 강의에 수강 신청하면 성공한다")
        void 학생이_수강신청에_성공한다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .email("student@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Users creator = Users.builder()
                    .id(2L)
                    .email("creator@mail.com")
                    .password("password")
                    .role(UserRole.CREATOR)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .title("Java Class")
                    .description("Java Basic")
                    .price(10000)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(1))
                    .finishDate(LocalDate.now().plusDays(10))
                    .status(ClassStatus.OPEN)
                    .user(creator)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);
            when(enrollmentRepository.existsByUserIdAndClassesId(1L, 10L)).thenReturn(false);
            when(enrollmentRepository.countByClassesIdAndStatusIn(eq(10L), anyList())).thenReturn(5);

            when(enrollmentRepository.save(any(Enrollments.class)))
                    .thenAnswer(invocation -> {
                        Enrollments enrollment = invocation.getArgument(0);
                        ReflectionTestUtils.setField(enrollment, "id", 100L);
                        return enrollment;
                    });

            // when
            Long enrollmentId = enrollmentService.createEnrollment(1L, request);

            // then
            assertThat(enrollmentId).isEqualTo(100L);

            verify(userQueryService, times(1)).check(1L);
            verify(classQueryService, times(1)).checkWithLock(10L);
            verify(enrollmentRepository, times(1)).save(any(Enrollments.class));
        }

        @Test
        @DisplayName("강사는 수강 신청할 수 없다")
        void 강사는_수강신청할_수_없다() {
            // given
            Users creator = Users.builder()
                    .id(1L)
                    .email("creator@mail.com")
                    .password("password")
                    .role(UserRole.CREATOR)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(creator);

            // when & then
            assertThatThrownBy(() -> enrollmentService.createEnrollment(1L, request))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("모집중이 아닌 강의는 신청할 수 없다")
        void 모집중이_아닌_강의는_신청할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .status(ClassStatus.CLOSED)
                    .capacity(10)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            // when & then
            assertThatThrownBy(() -> enrollmentService.createEnrollment(1L, request))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CLASS_NOT_OPEN);

            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("중복 신청 시 예외가 발생한다")
        void 중복_수강신청은_불가능하다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .status(ClassStatus.OPEN)
                    .capacity(10)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);
            when(enrollmentRepository.existsByUserIdAndClassesId(1L, 10L)).thenReturn(true);

            // when & then
            assertThatThrownBy(() -> enrollmentService.createEnrollment(1L, request))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_ENROLLED);

            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("정원이 가득 찬 경우 신청할 수 없다")
        void 정원초과_시_신청할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .status(ClassStatus.OPEN)
                    .capacity(10)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);
            when(enrollmentRepository.existsByUserIdAndClassesId(1L, 10L)).thenReturn(false);
            when(enrollmentRepository.countByClassesIdAndStatusIn(eq(10L), anyList())).thenReturn(10);

            // when & then
            assertThatThrownBy(() -> enrollmentService.createEnrollment(1L, request))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CLASS_CAPACITY_FULL);

            verify(enrollmentRepository, never()).save(any());
        }

        @Test
        @DisplayName("마지막 정원 신청 시 강의 상태가 CLOSED로 변경된다")
        void 마지막_정원_신청시_강의가_마감된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Users creator = Users.builder()
                    .id(2L)
                    .role(UserRole.CREATOR)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .status(ClassStatus.OPEN)
                    .capacity(10)
                    .user(creator)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);
            when(enrollmentRepository.existsByUserIdAndClassesId(1L, 10L)).thenReturn(false);
            when(enrollmentRepository.countByClassesIdAndStatusIn(eq(10L), anyList())).thenReturn(9);

            when(enrollmentRepository.save(any(Enrollments.class)))
                    .thenAnswer(invocation -> {
                        Enrollments enrollment = invocation.getArgument(0);
                        ReflectionTestUtils.setField(enrollment, "id", 101L);
                        return enrollment;
                    });

            // when
            Long enrollmentId = enrollmentService.createEnrollment(1L, request);

            // then
            assertThat(enrollmentId).isEqualTo(101L);
            assertThat(classes.getStatus()).isEqualTo(ClassStatus.CLOSED);
        }

        @Test
        @DisplayName("DB Unique 제약 위반 시 중복 신청 예외가 발생한다")
        void DB_제약조건_중복도_예외처리한다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .status(ClassStatus.OPEN)
                    .capacity(10)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);
            when(enrollmentRepository.existsByUserIdAndClassesId(1L, 10L)).thenReturn(false);
            when(enrollmentRepository.countByClassesIdAndStatusIn(eq(10L), anyList())).thenReturn(5);

            when(enrollmentRepository.save(any()))
                    .thenThrow(new DataIntegrityViolationException("duplicate"));

            // when & then
            assertThatThrownBy(() -> enrollmentService.createEnrollment(1L, request))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_ENROLLED);
        }
    }
}
