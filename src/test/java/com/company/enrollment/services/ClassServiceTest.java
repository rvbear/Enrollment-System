package com.company.enrollment.services;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
import com.company.enrollment.classes.dto.out.ClassGetDetailResponse;
import com.company.enrollment.classes.dto.out.ClassGetResponse;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.classes.service.ClassQueryService;
import com.company.enrollment.classes.service.ClassService;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.service.EnrollmentQueryService;
import com.company.enrollment.global.base.PageResponse;
import com.company.enrollment.global.exception.CustomException;
import com.company.enrollment.global.exception.ErrorCode;
import com.company.enrollment.users.domain.Users;
import com.company.enrollment.users.domain.enums.UserRole;
import com.company.enrollment.users.service.UserQueryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ClassServiceTest {

    @InjectMocks
    private ClassService classService;

    @Mock
    private ClassRepository classRepository;

    @Mock
    private ClassQueryService classQueryService;

    @Mock
    private UserQueryService userQueryService;

    @Mock
    private EnrollmentQueryService enrollmentQueryService;

    @Nested
    @DisplayName("강의 생성")
    class CreateClass {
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

            when(userQueryService.check(1L))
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
            verify(userQueryService, times(1)).check(1L);
            verify(classRepository, times(1)).save(any(Classes.class));

            assertThat(id).isEqualTo(1L);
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

            when(userQueryService.check(999L))
                    .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

            // when & then
            assertThatThrownBy(() -> classService.create(999L, classCreateRequest))
                    .isInstanceOf(CustomException.class);

            verify(classRepository, never()).save(any(Classes.class));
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

            when(userQueryService.check(2L))
                    .thenReturn(classmate);

            // when & then
            assertThatThrownBy(() -> classService.create(2L, classCreateRequest))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(classRepository, never()).save(any(Classes.class));
        }
    }

    @Nested
    @DisplayName("강의 상태 수정")
    class UpdateClassStatus {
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

            when(userQueryService.check(1L))
                    .thenReturn(creator);

            when(classRepository.findById(1L))
                    .thenReturn(java.util.Optional.of(classes));

            // when
            Long id = classService.updateStatus(1L, classStatusUpdateRequest);

            // then
            verify(userQueryService, times(1)).check(1L);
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

            when(userQueryService.check(2L))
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

            when(userQueryService.check(1L))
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

            when(userQueryService.check(2L))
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

            when(userQueryService.check(1L))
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

            when(userQueryService.check(1L))
                    .thenReturn(creator);

            when(classRepository.findById(1L))
                    .thenReturn(java.util.Optional.of(classes));

            // when & then
            assertThatThrownBy(() -> classService.updateStatus(1L, classStatusUpdateRequest))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_CLASS_STATUS_CHANGE);
        }
    }

    @Nested
    @DisplayName("강의 목록 조회")
    class GetClasses {

        @Test
        @DisplayName("유효한 사용자는 필터 없이 강의 목록을 조회할 수 있다 (기본 필터 적용)")
        void 유저는_필터없이_강의목록을_조회할_수_있다() {
            // given
            Long userId = 1L;

            Users user = Users.builder()
                    .id(userId)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Users creator = Users.builder()
                    .id(2L)
                    .email("creator@mail.com")
                    .password("password")
                    .role(UserRole.CREATOR)
                    .build();

            Classes class1 = Classes.builder()
                    .id(10L)
                    .title("Java")
                    .description("Java Class")
                    .price(10000)
                    .capacity(10)
                    .status(ClassStatus.OPEN)
                    .startDate(LocalDate.now().plusDays(5))
                    .finishDate(LocalDate.now().plusDays(10))
                    .user(creator)
                    .build();

            Classes class2 = Classes.builder()
                    .id(20L)
                    .title("Spring")
                    .description("Spring Class")
                    .price(20000)
                    .capacity(20)
                    .status(ClassStatus.CLOSED)
                    .startDate(LocalDate.now().plusDays(3))
                    .finishDate(LocalDate.now().plusDays(8))
                    .user(creator)
                    .build();

            Pageable pageable = PageRequest.of(0, 10); // sort 없음 → 기본 정렬 적용 대상

            Page<Classes> classPage = new PageImpl<>(
                    List.of(class1, class2),
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "startDate")),
                    2
            );

            when(userQueryService.check(userId))
                    .thenReturn(user);

            when(classRepository.findByStatusIn(anyList(), any(Pageable.class)))
                    .thenReturn(classPage);

            // when
            PageResponse<ClassGetResponse> result =
                    classService.get(userId, null, pageable);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(2);

            verify(userQueryService, times(1))
                    .check(userId);

            verify(classRepository, times(1))
                    .findByStatusIn(anyList(), any(Pageable.class));
        }

        @Test
        @DisplayName("필터에 null이 포함되면 예외가 발생한다")
        void 필터에_null이_포함되면_예외가_발생한다() {
            // given
            Long userId = 1L;

            Users user = Users.builder()
                    .id(userId)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            when(userQueryService.check(userId))
                    .thenReturn(user);

            List<ClassStatus> filter = Arrays.asList(ClassStatus.OPEN, null);

            Pageable pageable = PageRequest.of(0, 10);

            // when & then
            assertThatThrownBy(() ->
                    classService.get(userId, filter, pageable)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_CLASS_STATUS);

            verify(userQueryService, times(1))
                    .check(userId);

            verify(classRepository, never())
                    .findByStatusIn(anyList(), any(Pageable.class));
        }

        @Test
        @DisplayName("필터가 없으면 전체 상태 기준으로 조회된다 (기본 정책 적용)")
        void 필터가_없으면_전체_상태로_조회된다() {
            // given
            Long userId = 1L;

            Users user = Users.builder()
                    .id(userId)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(10L)
                    .title("Java")
                    .description("Java Class")
                    .price(10000)
                    .capacity(10)
                    .status(ClassStatus.DRAFT)
                    .startDate(LocalDate.now().plusDays(5))
                    .finishDate(LocalDate.now().plusDays(10))
                    .user(user)
                    .build();

            Pageable pageable = PageRequest.of(0, 10);

            Page<Classes> classPage = new PageImpl<>(
                    List.of(classes),
                    pageable,
                    1
            );

            when(userQueryService.check(userId))
                    .thenReturn(user);

            when(classRepository.findByStatusIn(anyList(), any(Pageable.class)))
                    .thenReturn(classPage);

            // when
            PageResponse<ClassGetResponse> result =
                    classService.get(userId, null, pageable);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getContent()).hasSize(1);

            verify(userQueryService, times(1))
                    .check(userId);

            verify(classRepository, times(1))
                    .findByStatusIn(anyList(), any(Pageable.class));
        }

        @Test
        @DisplayName("정렬이 없으면 startDate DESC 기본 정렬이 적용된다")
        void 기본정렬이_적용된다() {
            // given
            Long userId = 1L;

            Users user = Users.builder()
                    .id(userId)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Pageable pageable = PageRequest.of(0, 10); // sort 없음

            Page<Classes> classPage = Page.empty();

            when(userQueryService.check(userId))
                    .thenReturn(user);

            when(classRepository.findByStatusIn(anyList(), any(Pageable.class)))
                    .thenReturn(classPage);

            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

            // when
            classService.get(userId, null, pageable);

            // then
            verify(classRepository)
                    .findByStatusIn(anyList(), captor.capture());

            Pageable used = captor.getValue();

            assertThat(used.getSort().getOrderFor("startDate"))
                    .isNotNull();

            assertThat(used.getSort().getOrderFor("startDate").getDirection())
                    .isEqualTo(Sort.Direction.DESC);
        }
    }

    @Nested
    @DisplayName("강의 상세 조회")
    class GetClassDetail {
        @Test
        @DisplayName("유효한 유저는 강의 상세 조회에 성공한다")
        void 유효한_유저가_강의_상세조회_요청시_상세_정보를_반환한다() {
            // given
            Long userId = 1L;
            Long classId = 10L;

            Users user = Users.builder()
                    .id(userId)
                    .email("student@mail.com")
                    .role(UserRole.CLASSMATE)
                    .build();

            Users creator = Users.builder()
                    .id(2L)
                    .role(UserRole.CREATOR)
                    .build();

            Classes classes = Classes.builder()
                    .id(classId)
                    .title("Spring Boot Class")
                    .description("Backend Basic")
                    .price(10000)
                    .capacity(20)
                    .status(ClassStatus.OPEN)
                    .user(creator)
                    .build();

            when(userQueryService.check(userId)).thenReturn(user);
            when(classQueryService.check(classId)).thenReturn(classes);

            when(enrollmentQueryService.getCountByClassesIdAndStatusIn(
                    eq(classId),
                    eq(List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED))
            )).thenReturn(7);

            // when
            ClassGetDetailResponse response =
                    classService.getDetail(userId, classId);

            // then
            assertThat(response).isNotNull();
            assertThat(response.getClassesId()).isEqualTo(classId);
            assertThat(response.getTitle()).isEqualTo("Spring Boot Class");
            assertThat(response.getCapacity()).isEqualTo(20);
            assertThat(response.getCurrentNum()).isEqualTo(7);

            verify(userQueryService).check(userId);
            verify(classQueryService).check(classId);
            verify(enrollmentQueryService).getCountByClassesIdAndStatusIn(
                    classId,
                    List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED)
            );
        }

        @Test
        @DisplayName("유저가 존재하지 않으면 상세 조회에 실패한다")
        void 존재하지_않는_유저는_상세조회를_할_수_없다() {
            // given
            Long userId = 999L;
            Long classId = 10L;

            when(userQueryService.check(userId))
                    .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

            // when & then
            assertThatThrownBy(() ->
                    classService.getDetail(userId, classId)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(classQueryService, never()).check(anyLong());
            verify(enrollmentQueryService, never())
                    .getCountByClassesIdAndStatusIn(anyLong(), anyList());
        }

        @Test
        @DisplayName("존재하지 않는 강의는 상세 조회할 수 없다")
        void 존재하지_않는_강의는_예외가_발생한다() {
            // given
            Long userId = 1L;
            Long classId = 999L;

            Users user = Users.builder()
                    .id(userId)
                    .role(UserRole.CLASSMATE)
                    .build();

            when(userQueryService.check(userId)).thenReturn(user);
            when(classQueryService.check(classId))
                    .thenThrow(new CustomException(ErrorCode.CLASS_NOT_FOUND));

            // when & then
            assertThatThrownBy(() ->
                    classService.getDetail(userId, classId)
            )
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CLASS_NOT_FOUND);

            verify(enrollmentQueryService, never())
                    .getCountByClassesIdAndStatusIn(anyLong(), anyList());
        }

        @Test
        @DisplayName("신청 인원은 PENDING + CONFIRMED 기준으로 계산된다")
        void 신청인원을_계산한다() {
            // given
            Long userId = 1L;
            Long classId = 10L;

            Users user = Users.builder()
                    .id(userId)
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes classes = Classes.builder()
                    .id(classId)
                    .title("Data Structure")
                    .capacity(30)
                    .status(ClassStatus.OPEN)
                    .build();

            when(userQueryService.check(userId)).thenReturn(user);
            when(classQueryService.check(classId)).thenReturn(classes);

            when(enrollmentQueryService.getCountByClassesIdAndStatusIn(
                    eq(classId),
                    eq(List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED))
            )).thenReturn(12);

            // when
            ClassGetDetailResponse response =
                    classService.getDetail(userId, classId);

            // then
            assertThat(response.getCurrentNum()).isEqualTo(12);

            verify(enrollmentQueryService).getCountByClassesIdAndStatusIn(
                    classId,
                    List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED)
            );
        }
    }
}
