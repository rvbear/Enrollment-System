package com.company.enrollment.classes.dto.in;

import com.company.enrollment.classes.domain.enums.ClassStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassStatusUpdateRequest {
    private Long classId;
    private ClassStatus status;
}
