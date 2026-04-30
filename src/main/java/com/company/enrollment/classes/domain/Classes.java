package com.company.enrollment.classes.domain;

import com.company.enrollment.classes.domain.enums.ClassStatus;
import com.company.enrollment.classes.dto.in.ClassCreateRequest;
import com.company.enrollment.users.domain.Users;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "classes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Classes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;           // 제목

    @Column(nullable = false)
    private String description;     // 설명

    @Column(nullable = false)
    private Integer price;          // 가격

    @Column(nullable = false)
    private Integer capacity;       // 정원

    @Column(nullable = false)
    private LocalDate startDate;    // 시작일

    @Column(nullable = false)
    private LocalDate finishDate;   // 종료일

    @Enumerated(EnumType.STRING)
    private ClassStatus status;     // 상태

    @ManyToOne
    private Users user;             // 강사

    public static Classes from(Users user, ClassCreateRequest request) {
        return Classes.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .price(request.getPrice())
                .capacity(request.getCapacity())
                .startDate(request.getStartDate())
                .finishDate(request.getFinishDate())
                .status(ClassStatus.DRAFT)
                .user(user)
                .build();
    }

    public void updateStatus(ClassStatus classStatus) {
        this.status = classStatus;
    }
}
