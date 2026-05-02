package com.company.enrollment.classes.dto.out;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.classes.domain.enums.ClassStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassGetResponse {
    private Long classId;
    private String title;           // 제목
    private Integer price;          // 가격
    private Integer capacity;       // 정원
    private ClassStatus status;     // 상태

    public static ClassGetResponse from(Classes classes) {
        return ClassGetResponse.builder()
                .classId(classes.getId())
                .title(classes.getTitle())
                .price(classes.getPrice())
                .capacity(classes.getCapacity())
                .status(classes.getStatus())
                .build();
    }
}
