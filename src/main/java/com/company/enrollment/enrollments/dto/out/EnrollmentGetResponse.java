package com.company.enrollment.enrollments.dto.out;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.enrollments.domain.Enrollments;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.users.domain.Users;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentGetResponse {
    private Long id;
    private String classTitle;          // 강의 제목
    private String creatorName;         // 강사명
    private EnrollmentStatus status;    // 수강신청 상태

    public static EnrollmentGetResponse from(Enrollments enrollments) {
        return EnrollmentGetResponse.builder()
                .id(enrollments.getId())
                .classTitle(enrollments.getClasses().getTitle())
                .creatorName(enrollments.getUser().getUsername())
                .status(enrollments.getStatus())
                .build();
    }
}
