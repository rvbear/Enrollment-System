package com.company.enrollment.classes.dto.out;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.users.domain.Users;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassGetDetailResponse {
    private Long classesId;
    private String title;           // 제목
    private String description;     // 설명
    private Integer price;          // 가격
    private Integer capacity;       // 정원
    private LocalDate startDate;    // 시작일
    private LocalDate finishDate;   // 종료일
    private ClassStatus status;     // 상태
    private String creatorName;     // 강사명
    private Integer currentNum;     // 현재 신청 인원

    public static ClassGetDetailResponse from(Users users, Classes classes, int currentNum) {
        return ClassGetDetailResponse.builder()
                .classesId(classes.getId())
                .title(classes.getTitle())
                .description(classes.getDescription())
                .price(classes.getPrice())
                .capacity(classes.getCapacity())
                .startDate(classes.getStartDate())
                .finishDate(classes.getFinishDate())
                .status(classes.getStatus())
                .creatorName(users.getUsername())
                .currentNum(currentNum)
                .build();
    }
}
