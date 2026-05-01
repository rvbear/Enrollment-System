package com.company.enrollment.services;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.classes.dto.in.ClassStatusUpdateRequest;
import com.company.enrollment.classes.dto.out.ClassGetDetailResponse;
import com.company.enrollment.classes.dto.out.ClassGetResponse;
import com.company.enrollment.classes.repository.ClassRepository;
import com.company.enrollment.classes.service.ClassService;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.enrollments.service.EnrollmentQueryService;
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
import java.util.List;
import java.util.Optional;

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
    @DisplayName("강의 조회")
    class GetClass {
        @Test
        @DisplayName("필터가 없으면 전체 강의 목록을 조회한다")
        void 필터가_없으면_전체_강의_목록을_조회한다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes class1 = Classes.builder()
                    .id(1L)
                    .title("Class 1")
                    .description("Description 1")
                    .price(10000)
                    .capacity(10)
                    .status(ClassStatus.DRAFT)
                    .build();

            Classes class2 = Classes.builder()
                    .id(2L)
                    .title("Class 2")
                    .description("Description 2")
                    .price(20000)
                    .capacity(20)
                    .status(ClassStatus.OPEN)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(user);

            when(classRepository.findAll())
                    .thenReturn(java.util.List.of(class1, class2));

            // when
            java.util.List<ClassGetResponse> result = classService.get(1L, null);

            // then
            verify(userQueryService, times(1)).check(1L);
            verify(classRepository, times(1)).findAll();
            verify(classRepository, never()).findByStatusIn(anyList());

            assertThat(result).isNotNull();
            assertThat(result.size()).isEqualTo(2);

            assertThat(result.get(0).getId()).isEqualTo(1L);
            assertThat(result.get(0).getTitle()).isEqualTo("Class 1");

            assertThat(result.get(1).getId()).isEqualTo(2L);
            assertThat(result.get(1).getTitle()).isEqualTo("Class 2");
        }

        @Test
        @DisplayName("빈 필터 리스트이면 전체 강의 목록을 조회한다")
        void 빈_필터면_전체_강의_목록을_조회한다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            Classes class1 = Classes.builder()
                    .id(1L)
                    .title("Class 1")
                    .description("Description 1")
                    .price(10000)
                    .capacity(10)
                    .status(ClassStatus.DRAFT)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(user);

            when(classRepository.findAll())
                    .thenReturn(java.util.List.of(class1));

            // when
            java.util.List<ClassGetResponse> result =
                    classService.get(1L, java.util.Collections.emptyList());

            // then
            verify(classRepository, times(1)).findAll();
            verify(classRepository, never()).findByStatusIn(anyList());

            assertThat(result.size()).isEqualTo(1);
            assertThat(result.getFirst().getTitle()).isEqualTo("Class 1");
        }

        @Test
        @DisplayName("특정 상태 필터가 있으면 해당 상태의 강의 목록만 조회한다")
        void 특정_상태값으로_강의_목록을_조회한다() {
            // given
            Users user = Users.builder()
                    .id(1L)
                    .email("user@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            java.util.List<ClassStatus> filter = java.util.List.of(ClassStatus.OPEN, ClassStatus.DRAFT);

            Classes draftClass = Classes.builder()
                    .id(1L)
                    .title("Draft Class")
                    .description("Draft Description")
                    .price(15000)
                    .capacity(15)
                    .status(ClassStatus.DRAFT)
                    .build();

            Classes openClass = Classes.builder()
                    .id(2L)
                    .title("Open Class")
                    .description("Open Description")
                    .price(25000)
                    .capacity(25)
                    .status(ClassStatus.OPEN)
                    .build();

            when(userQueryService.check(1L))
                    .thenReturn(user);

            when(classRepository.findByStatusIn(filter))
                    .thenReturn(java.util.List.of(draftClass, openClass));

            // when
            java.util.List<ClassGetResponse> result = classService.get(1L, filter);

            // then
            verify(userQueryService, times(1)).check(1L);
            verify(classRepository, never()).findAll();
            verify(classRepository, times(1)).findByStatusIn(filter);

            assertThat(result).isNotNull();
            assertThat(result.size()).isEqualTo(2);

            assertThat(result.getFirst().getId()).isEqualTo(1L);
            assertThat(result.getFirst().getTitle()).isEqualTo("Draft Class");
            assertThat(result.getFirst().getStatus()).isEqualTo(ClassStatus.DRAFT);
        }

        @Test
        @DisplayName("존재하지 않는 사용자가 조회 요청하면 예외가 발생한다")
        void 존재하지_않는_사용자는_강의_목록을_조회할_수_없다() {
            // given
            when(userQueryService.check(999L))
                    .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

            // when & then
            assertThatThrownBy(() -> classService.get(999L, null))
                    .isInstanceOf(CustomException.class);

            verify(classRepository, never()).findAll();
            verify(classRepository, never()).findByStatusIn(anyList());
        }
    }

    @Nested
    @DisplayName("강의 상세 조회")
    class GetClassDetail {
        @Test
        @DisplayName("유효한 유저가 존재하는 강의 상세 조회를 요청하면 상세 정보 반환에 성공한다")
        void 유효한_유저가_강의_상세조회_요청시_상세_정보를_반환한다() {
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
                    .title("Spring Boot Class")
                    .description("Backend Basic")
                    .price(10000)
                    .capacity(20)
                    .startDate(LocalDate.now().plusDays(1))
                    .finishDate(LocalDate.now().plusDays(30))
                    .status(ClassStatus.OPEN)
                    .user(creator)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            // 현재 서비스 코드 기준:
            // classRepository.findById() 직접 사용
            // 추후 classService.check()로 변경 시 이 부분 수정 필요
            when(classRepository.findById(10L))
                    .thenReturn(Optional.of(classes));

            when(enrollmentQueryService.getCountByClassesIdAndStatusIn(
                    eq(10L),
                    eq(List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED))
            )).thenReturn(7);

            // when
            ClassGetDetailResponse response = classService.getDetail(1L, 10L);

            // then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(10L);
            assertThat(response.getTitle()).isEqualTo("Spring Boot Class");
            assertThat(response.getCapacity()).isEqualTo(20);

            verify(userQueryService, times(1)).check(1L);
            verify(classRepository, times(1)).findById(10L);
            verify(enrollmentQueryService, times(1))
                    .getCountByClassesIdAndStatusIn(
                            eq(10L),
                            eq(List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED))
                    );
        }

        @Test
        @DisplayName("존재하지 않는 유저가 강의 상세 조회를 요청하면 예외가 발생한다")
        void 존재하지_않는_유저는_강의_상세조회_불가능() {
            // given
            when(userQueryService.check(999L))
                    .thenThrow(new CustomException(ErrorCode.ACCESS_DENIED));

            // when & then
            assertThatThrownBy(() -> classService.getDetail(999L, 10L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ACCESS_DENIED);

            verify(classRepository, never()).findById(anyLong());
            verify(enrollmentQueryService, never())
                    .getCountByClassesIdAndStatusIn(anyLong(), anyList());
        }

        @Test
        @DisplayName("존재하지 않는 강의 상세 조회 요청 시 예외가 발생한다")
        void 존재하지_않는_강의는_상세조회를_할_수_없다() {
            // given
            Users classmate = Users.builder()
                    .id(1L)
                    .email("student@mail.com")
                    .password("password")
                    .role(UserRole.CLASSMATE)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);

            when(classRepository.findById(999L))
                    .thenReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> classService.getDetail(1L, 999L))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.CLASS_NOT_FOUND);

            verify(userQueryService, times(1)).check(1L);
            verify(classRepository, times(1)).findById(999L);

            verify(enrollmentQueryService, never())
                    .getCountByClassesIdAndStatusIn(anyLong(), anyList());
        }

        @Test
        @DisplayName("현재 신청 인원은 PENDING, CONFIRMED 상태 기준으로 조회된다")
        void 신청인원은_활성상태만_조회한다() {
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
                    .title("Data Structure")
                    .description("Algorithm")
                    .price(15000)
                    .capacity(30)
                    .status(ClassStatus.OPEN)
                    .user(creator)
                    .build();

            when(userQueryService.check(1L)).thenReturn(classmate);
            when(classRepository.findById(10L))
                    .thenReturn(Optional.of(classes));

            when(enrollmentQueryService.getCountByClassesIdAndStatusIn(
                    eq(10L),
                    eq(List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED))
            )).thenReturn(12);

            // when
            classService.getDetail(1L, 10L);

            // then
            verify(enrollmentQueryService, times(1))
                    .getCountByClassesIdAndStatusIn(
                            eq(10L),
                            eq(List.of(EnrollmentStatus.PENDING, EnrollmentStatus.CONFIRMED))
                    );
        }
    }
}
