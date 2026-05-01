package com.company.enrollment.enrollments.domain;

import com.company.enrollment.classes.domain.Classes;
import com.company.enrollment.enrollments.domain.enums.EnrollmentStatus;
import com.company.enrollment.users.domain.Users;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "enrollments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Enrollments {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                    // 고유값

    @Enumerated(EnumType.STRING)
    private EnrollmentStatus status;    // 신청 상태

    @Column(name = "applied_at")
    private LocalDateTime appliedAt;    // 신청 시간

    @Column(name = "paid_at")
    private LocalDateTime paidAt;       // 결제 시간

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;  // 취소 시간

    @ManyToOne
    @JoinColumn(name = "class_id")
    private Classes classes;            // 강의

    @ManyToOne
    @JoinColumn(name = "user_id")
    private Users user;                // 신청 학생

    public static Enrollments from(Users user, Classes classes, EnrollmentStatus status) {
        return Enrollments.builder()
                .status(status)
                .appliedAt(LocalDateTime.now())
                .classes(classes)
                .user(user)
                .build();
    }

    public void confirm() {
        this.status = EnrollmentStatus.CONFIRMED;
        this.paidAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = EnrollmentStatus.CANCELLED;
        this.cancelledAt = LocalDateTime.now();
    }

    public void apply() {
        this.status = EnrollmentStatus.PENDING;
        this.paidAt = LocalDateTime.now();
    }
}
