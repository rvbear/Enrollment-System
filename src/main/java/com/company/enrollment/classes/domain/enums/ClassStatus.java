package com.company.enrollment.classes.domain.enums;

import lombok.Getter;

@Getter
public enum ClassStatus {
    DRAFT(0, "DRAFT"),
    OPEN(1, "OPEN"),
    FULL(2, "FULL"),
    CLOSED(3, "CLOSED");

    private final int num;
    private final String label;

    ClassStatus(int num, String label) {
        this.num = num;
        this.label = label;
    }
}
