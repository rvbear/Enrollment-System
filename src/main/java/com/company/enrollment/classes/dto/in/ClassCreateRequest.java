package com.company.enrollment.classes.dto.in;

import lombok.*;
import java.time.LocalDate;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassCreateRequest {
    private String title;           // 제목
    private String description;     // 설명
    private Integer price;          // 가격
    private Integer capacity;       // 정원
    private LocalDate startDate;    // 시작일
    private LocalDate finishDate;   // 종료일
}
