package com.company.enrollment.enrollments.dto.out;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.users.dto.out.UserGetResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentGetByClassResponse {
    private Long classId;
    private String classTitle;
    private List<UserGetResponse> classMateList;

    public static EnrollmentGetByClassResponse from(List<Enrollments> enrollments) {
        // 같은 강의 기준으로 grouping 된 리스트이므로 첫 번째 데이터 기준 사용
        Classes classes = enrollments.getFirst().getClasses();

        return EnrollmentGetByClassResponse.builder()
                .classId(classes.getId())
                .classTitle(classes.getTitle())
                .classMateList(
                        enrollments.stream()
                                .map(enrollment ->
                                        UserGetResponse.from(enrollment.getUser())
                                )
                                .toList()
                )
                .build();
    }
}
