package com.company.enrollment.services;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.service.ClassCommonService;
import com.company.enrollment.classes.service.ClassQueryService;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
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
import java.time.LocalDateTime;
import java.util.Optional;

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

    @Mock
    private ClassCommonService classCommonService;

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

    @Nested
    @DisplayName("결제 확정")
    class ConfirmEnrollment {
        @Test
        @DisplayName("학생이 본인의 PENDING 상태 수강 신청을 결제하면 CONFIRMED로 변경된다")
        void 학생이_수강신청_결제를_확정한다() {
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
                    .title("Spring Class")
                    .description("Backend")
                    .price(10000)
                    .capacity(10)
                    .status(ClassStatus.OPEN)
                    .user(creator)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.PENDING)
                    .classes(classes)
                    .user(classmate)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(classmate);

            when(enrollmentRepository.findById(100L))
                    .thenReturn(Optional.of(enrollment));

            // when
            Long result = enrollmentService.confirmEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);
            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CONFIRMED);

            verify(userQueryService, times(1)).check(1L);
            verify(enrollmentRepository, times(1)).findById(100L);
        }

        @Test
        @DisplayName("존재하지 않는 수강 신청 내역이면 결제할 수 없다")
        void 존재하지_않는_수강신청은_결제할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(classmate);

            when(enrollmentRepository.findById(999L))
                    .thenReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> enrollmentService.confirmEnrollment(1L, 999L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ENROLLMENT_NOT_FOUND);

            verify(userQueryService, times(1)).check(1L);
            verify(enrollmentRepository, times(1)).findById(999L);
        }

        @Test
        @DisplayName("이미 결제 완료된 수강 신청은 다시 결제할 수 없다")
        void 이미_결제완료된_수강신청은_재결제할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.CONFIRMED)
                    .user(classmate)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(classmate);

            when(enrollmentRepository.findById(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.confirmEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM);

            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CONFIRMED);
        }

        @Test
        @DisplayName("이미 취소된 수강 신청은 결제할 수 없다")
        void 취소된_수강신청은_결제할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.CANCELLED)
                    .user(classmate)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(classmate);

            when(enrollmentRepository.findById(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.confirmEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM);

            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);
        }

        @Test
        @DisplayName("존재하지 않는 유저는 결제를 진행할 수 없다")
        void 존재하지_않는_유저는_결제할_수_없다() {
            // given
            when(userQueryService.check(999L))
                    .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

            // when & then
            assertThatThrownBy(() -> enrollmentService.confirmEnrollment(999L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(enrollmentRepository, never()).findById(anyLong());
        }

        @Test
        @DisplayName("본인이 아닌 다른 유저의 강의 결제를 진행할 수 없다")
        void 본인_수강신청이_아닐_경우_결제할_수_없다() {
            // given
            Users requester = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Users owner = Users.builder()
                    .id(2L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.PENDING)
                    .user(owner) // 실제 신청자
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(requester);

            when(enrollmentRepository.findById(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.confirmEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.PENDING);
        }
    }

    @Nested
    @DisplayName("결제 취소")
    class CancelEnrollment {
        @Test
        @DisplayName("PENDING 상태 수강 신청은 즉시 취소 가능하다")
        void 결제전_수강신청은_취소할_수_있다() {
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
                    .startDate(LocalDate.now().plusDays(10))
                    .user(creator)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.PENDING)
                    .user(classmate)
                    .classes(classes)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(enrollmentRepository.findById(100L)).thenReturn(Optional.of(enrollment));

            // when
            Long result = enrollmentService.cancelEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);
            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);

            verify(classCommonService, times(1)).reopenClassIfNeeded(classes);
        }

        @Test
        @DisplayName("CONFIRMED 상태이며 강의 시작 3일 전 + 결제 5일 이내면 취소 가능하다")
        void 결제후_조건내에서는_취소할_수_있다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .status(ClassStatus.CLOSED)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(7)) // 3일 전보다 여유
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(LocalDateTime.now().minusDays(2)) // 5일 이내
                    .user(classmate)
                    .classes(classes)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(enrollmentRepository.findById(100L)).thenReturn(Optional.of(enrollment));

            // when
            Long result = enrollmentService.cancelEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);
            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.CANCELLED);

            verify(classCommonService, times(1)).reopenClassIfNeeded(classes);
        }

        @Test
        @DisplayName("이미 취소된 수강 신청은 다시 취소할 수 없다")
        void 이미_취소된_신청은_재취소할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.CANCELLED)
                    .user(classmate)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(enrollmentRepository.findById(100L)).thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.cancelEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_CANCELED);

            verify(classCommonService, never()).reopenClassIfNeeded(any());
        }

        @Test
        @DisplayName("다른 사용자의 수강 신청은 취소할 수 없다")
        void 타인_수강신청은_취소할_수_없다() {
            // given
            Users requester = Users.builder()
                    .id(1L)
                    .build();

            Users owner = Users.builder()
                    .id(2L)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.PENDING)
                    .user(owner)
                    .build();

            when(userQueryService.check(1L)).thenReturn(requester);
            when(enrollmentRepository.findById(100L)).thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.cancelEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(classCommonService, never()).reopenClassIfNeeded(any());
        }

        @Test
        @DisplayName("결제 후 5일이 초과하면 취소할 수 없다")
        void 결제후_5일초과시_취소불가() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(LocalDateTime.now().minusDays(6)) // 5일 초과
                    .user(classmate)
                    .classes(classes)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(enrollmentRepository.findById(100L)).thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.cancelEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CANCEL_PERIOD_EXPIRED);

            verify(classCommonService, never()).reopenClassIfNeeded(any());
        }

        @Test
        @DisplayName("강의 시작 3일 이내면 결제 완료 후 취소할 수 없다")
        void 강의시작_3일이내면_취소불가() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(2)) // 3일 이내
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(LocalDateTime.now().minusDays(1))
                    .user(classmate)
                    .classes(classes)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(enrollmentRepository.findById(100L)).thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() -> enrollmentService.cancelEnrollment(1L, 100L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CANCEL_PERIOD_EXPIRED);

            verify(classCommonService, never()).reopenClassIfNeeded(any());
        }
    }
}
