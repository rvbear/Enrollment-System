package com.company.enrollment.services;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.service.ClassCommandService;
import com.company.enrollment.classes.service.ClassQueryService;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.dto.in.EnrollmentCreateRequest;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByClassResponse;
import com.company.enrollment.enrollments.dto.out.EnrollmentGetByUserResponse;
import com.company.enrollment.enrollments.repository.EnrollmentRepository;
import com.company.enrollment.enrollments.service.EnrollmentCommandService;
import com.company.enrollment.enrollments.service.EnrollmentQueryService;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
    private ClassCommandService classCommandService;

    @Mock
    private EnrollmentQueryService enrollmentQueryService;

    @Mock
    private EnrollmentCommandService enrollmentCommandService;

    @Nested
    @DisplayName("수강 신청")
    class CreateEnrollment {
        @Test
        @DisplayName("학생이 OPEN 강의에 신청하면 PENDING 상태로 수강 신청된다")
        void 학생이_OPEN_강의에_신청하면_PENDING_수강신청이_생성된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .email("student@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .title("OPEN CLASS")
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(5))
                    .status(ClassStatus.OPEN)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            when(enrollmentRepository.existsByUserIdAndClassesIdAndStatusIn(
                    eq(1L),
                    eq(10L),
                    anyList()
            )).thenReturn(false);

            when(enrollmentRepository.countByUserIdAndClassesIdAndAppliedAtAfter(
                    eq(1L),
                    eq(10L),
                    any(LocalDateTime.class)
            )).thenReturn(0);

            when(enrollmentRepository.countByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(5);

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

            verify(enrollmentRepository, times(1))
                    .save(any(Enrollments.class));
        }

        @Test
        @DisplayName("학생이 아닌 경우 수강 신청할 수 없다")
        void 학생이_아니면_수강신청_예외가_발생한다() {
            // given
            Users creator = Users.builder()
                    .id(1L)
                    .role(UserRole.CREATOR)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(creator);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.createEnrollment(1L, request)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(enrollmentRepository, never())
                    .save(any());
        }

        @Test
        @DisplayName("시작된 강의는 신청할 수 없다")
        void 시작된_강의는_신청할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now()) // 오늘 시작
                    .status(ClassStatus.OPEN)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.createEnrollment(1L, request)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CLASS_NOT_APPLY);
        }

        @Test
        @DisplayName("이미 신청한 강의는 중복 신청할 수 없다")
        void 중복_수강신청시_예외가_발생한다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(3))
                    .status(ClassStatus.OPEN)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            when(enrollmentRepository.existsByUserIdAndClassesIdAndStatusIn(
                    eq(1L),
                    eq(10L),
                    anyList()
            )).thenReturn(true);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.createEnrollment(1L, request)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_ENROLLED);
        }

        @Test
        @DisplayName("하루 3회 초과 신청 시 수강 신청할 수 없다")
        void 하루_3회_초과_신청시_예외가_발생한다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(3))
                    .status(ClassStatus.OPEN)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            when(enrollmentRepository.existsByUserIdAndClassesIdAndStatusIn(
                    eq(1L),
                    eq(10L),
                    anyList()
            )).thenReturn(false);

            when(enrollmentRepository.countByUserIdAndClassesIdAndAppliedAtAfter(
                    eq(1L),
                    eq(10L),
                    any(LocalDateTime.class)
            )).thenReturn(3);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.createEnrollment(1L, request)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ENROLLMENT_ATTEMPT_LIMIT_EXCEEDED);
        }


        @Test
        @DisplayName("정원이 가득 찬 경우 WAITING 상태로 대기열 등록된다")
        void 정원초과시_WAITING_상태로_등록된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(3))
                    .status(ClassStatus.FULL)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            when(enrollmentRepository.existsByUserIdAndClassesIdAndStatusIn(
                    eq(1L),
                    eq(10L),
                    anyList()
            )).thenReturn(false);

            when(enrollmentRepository.countByUserIdAndClassesIdAndAppliedAtAfter(
                    eq(1L),
                    eq(10L),
                    any(LocalDateTime.class)
            )).thenReturn(0);

            when(enrollmentRepository.countByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(10);

            when(enrollmentQueryService.getCountByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(2);

            when(enrollmentRepository.save(any(Enrollments.class)))
                    .thenAnswer(invocation -> {
                        Enrollments enrollment = invocation.getArgument(0);
                        ReflectionTestUtils.setField(enrollment, "id", 200L);
                        return enrollment;
                    });

            // when
            Long enrollmentId = enrollmentService.createEnrollment(1L, request);

            // then
            assertThat(enrollmentId).isEqualTo(200L);

            verify(enrollmentRepository, times(1))
                    .save(any(Enrollments.class));
        }


        @Test
        @DisplayName("대기열 최대 인원 초과 시 신청이 불가능하다")
        void 대기열_초과_신청시_예외가_발생한다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(3))
                    .status(ClassStatus.FULL)
                    .build();

            EnrollmentCreateRequest request = EnrollmentCreateRequest.builder()
                    .classId(10L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classQueryService.checkWithLock(10L)).thenReturn(classes);

            when(enrollmentRepository.existsByUserIdAndClassesIdAndStatusIn(
                    eq(1L),
                    eq(10L),
                    anyList()
            )).thenReturn(false);

            when(enrollmentRepository.countByUserIdAndClassesIdAndAppliedAtAfter(
                    eq(1L),
                    eq(10L),
                    any(LocalDateTime.class)
            )).thenReturn(0);

            when(enrollmentRepository.countByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(10);

            when(enrollmentQueryService.getCountByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(30); // capacity(10) * 3

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.createEnrollment(1L, request)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.WAIT_QUEUE_FULL);
        }
    }

    @Nested
    @DisplayName("결제 확정")
    class ConfirmEnrollment {

        @Test
        @DisplayName("PENDING 상태의 본인 수강 신청은 결제 확정된다")
        void PENDING_상태_수강신청은_결제_확정된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(5))
                    .status(ClassStatus.OPEN)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(classmate)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now().minusHours(2))
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            when(classQueryService.checkWithLock(10L))
                    .thenReturn(classes);

            when(enrollmentRepository.countByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(5);

            // when
            Long result = enrollmentService.confirmEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);

            verify(enrollmentRepository, times(1))
                    .findByIdForUpdate(100L);

            verify(classQueryService, times(1))
                    .checkWithLock(10L);
        }


        @Test
        @DisplayName("존재하지 않는 수강 신청은 결제할 수 없다")
        void 존재하지_않는_수강신청은_결제할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(999L))
                    .thenReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.confirmEnrollment(1L, 999L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ENROLLMENT_NOT_FOUND);
        }


        @Test
        @DisplayName("본인 수강 신청이 아니면 결제할 수 없다")
        void 타인_수강신청은_결제할_수_없다() {
            // given
            Users owner = Users.builder()
                    .id(2L)
                    .build();

            Users requester = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(3))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(owner)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now())
                    .build();

            when(userQueryService.check(1L)).thenReturn(requester);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.confirmEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);
        }


        @Test
        @DisplayName("WAITING 상태는 결제할 수 없다")
        void WAITING_상태는_결제할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(classmate)
                    .classes(classes)
                    .status(EnrollmentStatus.WAITING)
                    .appliedAt(LocalDateTime.now())
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.confirmEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM);
        }


        @Test
        @DisplayName("이미 CONFIRMED 상태면 결제할 수 없다")
        void 이미_결제완료면_재결제시_예외가_발생한다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(classmate)
                    .classes(classes)
                    .status(EnrollmentStatus.CONFIRMED)
                    .appliedAt(LocalDateTime.now())
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.confirmEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_ENROLLMENT_STATUS_FOR_CONFIRM);
        }


        @Test
        @DisplayName("강의 시작 이후 결제 요청 시 자동 취소된다")
        void 강의_시작후_결제시도시_자동_취소된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now()) // 이미 시작
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(classmate)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now().minusHours(2))
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            when(classQueryService.checkWithLock(10L))
                    .thenReturn(classes);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.confirmEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_CANCELED);
        }


        @Test
        @DisplayName("결제 기한 하루 초과 시 자동 취소 후 대기열 승격 처리된다")
        void 결제기한_초과시_자동취소_및_대기열이_승격된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(5))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(classmate)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now().minusDays(2)) // 하루 초과
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            when(classQueryService.checkWithLock(10L))
                    .thenReturn(classes);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.confirmEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_CANCELED);

            verify(classCommandService, times(1))
                    .recalculateClassStatus(classes);

            verify(enrollmentCommandService, times(1))
                    .promoteNextWaitingUser(classes);
        }


        @Test
        @DisplayName("결제 완료 후 정원 도달 시 강의 상태는 FULL로 변경된다")
        void 결제완료후_정원도달시_FULL_변경된다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .capacity(10)
                    .startDate(LocalDate.now().plusDays(5))
                    .status(ClassStatus.OPEN)
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(classmate)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now().minusHours(1))
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            when(classQueryService.checkWithLock(10L))
                    .thenReturn(classes);

            when(enrollmentRepository.countByClassesIdAndStatusIn(
                    eq(10L),
                    anyList()
            )).thenReturn(10);

            // when
            Long result = enrollmentService.confirmEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);

            assertThat(classes.getStatus())
                    .isEqualTo(ClassStatus.FULL);
        }
    }

    @Nested
    @DisplayName("수강 신청 취소")
    class CancelEnrollment {

        @Test
        @DisplayName("존재하지 않는 수강 신청은 취소할 수 없다")
        void 존재하지_않는_수강신청은_취소할_수_없다() {
            // given
            when(userQueryService.check(1L)).thenReturn(
                    Users.builder().id(1L).build()
            );

            when(enrollmentRepository.findByIdForUpdate(999L))
                    .thenReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.cancelEnrollment(1L, 999L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ENROLLMENT_NOT_FOUND);
        }


        @Test
        @DisplayName("본인 수강 신청이 아니면 취소할 수 없다")
        void 타인_수강신청은_취소할_수_없다() {
            // given
            Users requester = Users.builder()
                    .id(1L)
                    .build();

            Users owner = Users.builder()
                    .id(2L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(owner)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .build();

            when(userQueryService.check(1L)).thenReturn(requester);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.cancelEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);
        }


        @Test
        @DisplayName("이미 취소된 수강 신청은 다시 취소할 수 없다")
        void 이미_취소된_수강신청은_재취소할_수_없다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.CANCELLED)
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.cancelEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ALREADY_CANCELED);
        }


        @Test
        @DisplayName("WAITING 상태는 즉시 취소 가능하다")
        void WAITING_상태는_즉시_취소된다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.WAITING)
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when
            Long result = enrollmentService.cancelEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);

            verify(classCommandService, times(1))
                    .recalculateClassStatus(classes);

            verify(enrollmentCommandService, never())
                    .promoteNextWaitingUser(any());
        }


        @Test
        @DisplayName("PENDING 상태는 취소 후 대기열 승격이 진행된다")
        void PENDING_상태는_취소_후_대기열_승격한다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now())
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when
            Long result = enrollmentService.cancelEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);

            verify(enrollmentCommandService, times(1))
                    .promoteNextWaitingUser(classes);

            verify(classCommandService, times(1))
                    .recalculateClassStatus(classes);
        }


        @Test
        @DisplayName("CONFIRMED 상태라도 시작 3일 전 + 결제 후 5일 이내면 취소 가능하다")
        void CONFIRMED_조건충족시_취소_가능하다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(7))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(LocalDateTime.now().minusDays(2))
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when
            Long result = enrollmentService.cancelEnrollment(1L, 100L);

            // then
            assertThat(result).isEqualTo(100L);

            verify(enrollmentCommandService, times(1))
                    .promoteNextWaitingUser(classes);

            verify(classCommandService, times(1))
                    .recalculateClassStatus(classes);
        }


        @Test
        @DisplayName("CONFIRMED 상태라도 강의 시작 3일 이내면 취소가 불가능하다")
        void CONFIRMED_강의임박시_취소할_수_없다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(2)) // 3일 미만
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(LocalDateTime.now().minusDays(1))
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.cancelEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CANCEL_PERIOD_EXPIRED);
        }


        @Test
        @DisplayName("CONFIRMED 상태라도 결제 후 5일 초과면 취소가 불가능하다")
        void CONFIRMED_결제기한초과시_취소할_수_없다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(LocalDateTime.now().minusDays(6)) // 5일 초과
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.cancelEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CANCEL_PERIOD_EXPIRED);
        }


        @Test
        @DisplayName("CONFIRMED 상태에서 paidAt이 없으면 취소가 불가능하다")
        void CONFIRMED_paidAt_없으면_취소할_수_없다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .startDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment = Enrollments.builder()
                    .id(100L)
                    .user(user)
                    .classes(classes)
                    .status(EnrollmentStatus.CONFIRMED)
                    .paidAt(null)
                    .build();

            when(userQueryService.check(1L)).thenReturn(user);

            when(enrollmentRepository.findByIdForUpdate(100L))
                    .thenReturn(Optional.of(enrollment));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.cancelEnrollment(1L, 100L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CANCEL_PERIOD_EXPIRED);
        }
    }

    @Nested
    @DisplayName("수강 신청 목록 조회")
    class GetEnrollments {

        @Test
        @DisplayName("존재하지 않는 유저면 예외가 발생한다")
        void 존재하지_않는_유저는_수강신청_목록_조회시_예외가_발생한다() {
            // given
            when(userQueryService.check(999L))
                    .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.getEnrollmentsByUser(999L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(enrollmentRepository, never())
                    .findAllByUserIdOrderByAppliedAtDesc(anyLong());
        }


        @Test
        @DisplayName("수강 신청 내역이 없으면 빈 리스트를 반환한다")
        void 수강신청_내역이_없으면_빈리스트_반환한다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .email("user@test.com")
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(user);

            when(enrollmentRepository.findAllByUserIdOrderByAppliedAtDesc(1L))
                    .thenReturn(Collections.emptyList());

            // when
            List<EnrollmentGetByUserResponse> result =
                    enrollmentService.getEnrollmentsByUser(1L);

            // then
            assertThat(result).isNotNull();
            assertThat(result).isEmpty();

            verify(userQueryService, times(1))
                    .check(1L);

            verify(enrollmentRepository, times(1))
                    .findAllByUserIdOrderByAppliedAtDesc(1L);
        }


        @Test
        @DisplayName("수강 신청 내역이 존재하면 신청일 최신순으로 반환한다")
        void 수강신청_목록_조회시_신청일_최신순으로_반환한다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .email("user@test.com")
                    .build();

            Classes class1 = Classes.builder()
                    .id(101L)
                    .title("Spring Boot")
                    .price(10000)
                    .capacity(10)
                    .build();

            Classes class2 = Classes.builder()
                    .id(102L)
                    .title("JPA")
                    .price(20000)
                    .capacity(20)
                    .build();

            Enrollments enrollment1 = Enrollments.builder()
                    .id(1L)
                    .user(user)
                    .classes(class2)
                    .status(EnrollmentStatus.CONFIRMED)
                    .appliedAt(LocalDateTime.now().minusDays(1))
                    .paidAt(LocalDateTime.now().minusHours(20))
                    .build();

            Enrollments enrollment2 = Enrollments.builder()
                    .id(2L)
                    .user(user)
                    .classes(class1)
                    .status(EnrollmentStatus.PENDING)
                    .appliedAt(LocalDateTime.now().minusDays(3))
                    .build();

            List<Enrollments> enrollments =
                    List.of(enrollment1, enrollment2);

            when(userQueryService.check(1L))
                    .thenReturn(user);

            when(enrollmentRepository.findAllByUserIdOrderByAppliedAtDesc(1L))
                    .thenReturn(enrollments);

            // when
            List<EnrollmentGetByUserResponse> result =
                    enrollmentService.getEnrollmentsByUser(1L);

            // then
            assertThat(result).hasSize(2);

            // 최신순 첫 번째
            assertThat(result.get(0).getId()).isEqualTo(1L);
            assertThat(result.get(0).getStatus())
                    .isEqualTo(EnrollmentStatus.CONFIRMED);

            // 두 번째
            assertThat(result.get(1).getId()).isEqualTo(2L);
            assertThat(result.get(1).getStatus())
                    .isEqualTo(EnrollmentStatus.PENDING);

            verify(userQueryService, times(1))
                    .check(1L);

            verify(enrollmentRepository, times(1))
                    .findAllByUserIdOrderByAppliedAtDesc(1L);
        }


        @Test
        @DisplayName("Repository 조회 결과가 여러 건이어도 모두 DTO 변환된다")
        void 여러건_조회시_전체_DTO_변환된다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .build();

            Classes classes = Classes.builder()
                    .id(100L)
                    .title("Test Class")
                    .price(5000)
                    .capacity(5)
                    .build();

            List<Enrollments> enrollments = List.of(
                    Enrollments.builder()
                            .id(1L)
                            .user(user)
                            .classes(classes)
                            .status(EnrollmentStatus.PENDING)
                            .appliedAt(LocalDateTime.now().minusHours(1))
                            .build(),

                    Enrollments.builder()
                            .id(2L)
                            .user(user)
                            .classes(classes)
                            .status(EnrollmentStatus.CONFIRMED)
                            .appliedAt(LocalDateTime.now().minusHours(2))
                            .paidAt(LocalDateTime.now().minusHours(1))
                            .build(),

                    Enrollments.builder()
                            .id(3L)
                            .user(user)
                            .classes(classes)
                            .status(EnrollmentStatus.CANCELLED)
                            .appliedAt(LocalDateTime.now().minusHours(3))
                            .cancelledAt(LocalDateTime.now().minusHours(2))
                            .build()
            );

            when(userQueryService.check(1L))
                    .thenReturn(user);

            when(enrollmentRepository.findAllByUserIdOrderByAppliedAtDesc(1L))
                    .thenReturn(enrollments);

            // when
            List<EnrollmentGetByUserResponse> result =
                    enrollmentService.getEnrollmentsByUser(1L);

            // then
            assertThat(result).hasSize(3);

            assertThat(result)
                    .extracting(EnrollmentGetByUserResponse::getStatus)
                    .containsExactly(
                            EnrollmentStatus.PENDING,
                            EnrollmentStatus.CONFIRMED,
                            EnrollmentStatus.CANCELLED
                    );
        }
    }

    @Nested
    @DisplayName("강의별 수강생 목록 조회")
    class GetEnrollmentsByClass {

        @Test
        @DisplayName("강사는 자신이 만든 강의의 결제 완료된 수강생 목록을 강의별로 조회할 수 있다")
        void 강사는_강의별_수강생_목록을_조회할_수_있다() {
            // given
            Users creator = Users.builder()
                    .id(1L)
                    .email("creator@mail.com")
                    .password("password")
                    .role(UserRole.CREATOR)
                    .build();

            Users student1 = Users.builder()
                    .id(2L)
                    .email("student1@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Users student2 = Users.builder()
                    .id(3L)
                    .email("student2@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes class1 = Classes.builder()
                    .id(10L)
                    .title("Java Class")
                    .user(creator)
                    .status(ClassStatus.OPEN)
                    .capacity(10)
                    .price(10000)
                    .startDate(LocalDate.now().plusDays(5))
                    .finishDate(LocalDate.now().plusDays(10))
                    .build();

            Classes class2 = Classes.builder()
                    .id(20L)
                    .title("Spring Class")
                    .user(creator)
                    .status(ClassStatus.OPEN)
                    .capacity(10)
                    .price(20000)
                    .startDate(LocalDate.now().plusDays(5))
                    .finishDate(LocalDate.now().plusDays(10))
                    .build();

            Enrollments enrollment1 = Enrollments.builder()
                    .id(100L)
                    .user(student1)
                    .classes(class1)
                    .status(EnrollmentStatus.CONFIRMED)
                    .appliedAt(LocalDateTime.now().minusHours(3))
                    .build();

            Enrollments enrollment2 = Enrollments.builder()
                    .id(101L)
                    .user(student2)
                    .classes(class1)
                    .status(EnrollmentStatus.CONFIRMED)
                    .appliedAt(LocalDateTime.now().minusHours(2))
                    .build();

            Enrollments enrollment3 = Enrollments.builder()
                    .id(102L)
                    .user(student1)
                    .classes(class2)
                    .status(EnrollmentStatus.CONFIRMED)
                    .appliedAt(LocalDateTime.now().minusHours(1))
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(creator);

            when(enrollmentRepository
                    .findAllByClassesUserIdAndStatusOrderByAppliedAtDesc(
                            1L,
                            EnrollmentStatus.CONFIRMED
                    ))
                    .thenReturn(List.of(
                            enrollment3,
                            enrollment2,
                            enrollment1
                    ));

            // when
            List<EnrollmentGetByClassResponse> result =
                    enrollmentService.getEnrollmentsByClass(1L);

            // then
            assertThat(result).hasSize(2);

            // 최신 신청 순서 기준 class2 먼저
            assertThat(result.get(0).getClassId()).isEqualTo(20L);
            assertThat(result.get(0).getClassTitle()).isEqualTo("Spring Class");
            assertThat(result.get(0).getClassMateList()).hasSize(1);

            assertThat(result.get(1).getClassId()).isEqualTo(10L);
            assertThat(result.get(1).getClassTitle()).isEqualTo("Java Class");
            assertThat(result.get(1).getClassMateList()).hasSize(2);

            verify(userQueryService, times(1)).check(1L);
            verify(enrollmentRepository, times(1))
                    .findAllByClassesUserIdAndStatusOrderByAppliedAtDesc(
                            1L,
                            EnrollmentStatus.CONFIRMED
                    );
        }

        @Test
        @DisplayName("학생은 강의별 수강생 목록을 조회할 수 없다")
        void 학생은_강의별_수강생_목록을_조회할_수_없다() {
            // given
            Users student = Users.builder()
                    .id(2L)
                    .email("student@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            when(userQueryService.check(2L))
                    .thenReturn(student);

            // when & then
            assertThatThrownBy(() ->
                    enrollmentService.getEnrollmentsByClass(2L)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(enrollmentRepository, never())
                    .findAllByClassesUserIdAndStatusOrderByAppliedAtDesc(
                            anyLong(),
                            any()
                    );
        }

        @Test
        @DisplayName("강사가 만든 강의에 결제 완료된 수강생이 없으면 빈 리스트를 반환한다")
        void 결제완료된_수강생이_없으면_빈리스트를_반환한다() {
            // given
            Users creator = Users.builder()
                    .id(1L)
                    .email("creator@mail.com")
                    .password("password")
                    .role(UserRole.CREATOR)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(creator);

            when(enrollmentRepository
                    .findAllByClassesUserIdAndStatusOrderByAppliedAtDesc(
                            1L,
                            EnrollmentStatus.CONFIRMED
                    ))
                    .thenReturn(Collections.emptyList());

            // when
            List<EnrollmentGetByClassResponse> result =
                    enrollmentService.getEnrollmentsByClass(1L);

            // then
            assertThat(result).isEmpty();

            verify(userQueryService, times(1)).check(1L);
            verify(enrollmentRepository, times(1))
                    .findAllByClassesUserIdAndStatusOrderByAppliedAtDesc(
                            1L,
                            EnrollmentStatus.CONFIRMED
                    );
        }
    }
}
