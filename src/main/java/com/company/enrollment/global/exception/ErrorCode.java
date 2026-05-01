package com.company.enrollment.global.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    // AUTH
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "AUTH_001", "로그인이 필요합니다."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "AUTH_002", "접근 권한이 없습니다."),

    // USERS
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_001", "사용자를 찾을 수 없습니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "USER_002", "이미 사용 중인 이메일입니다."),

    // CLASSES
    CLASS_NOT_FOUND(HttpStatus.NOT_FOUND, "CLASS_001", "강의를 찾을 수 없습니다."),
    CLASS_ALREADY_CLOSED(HttpStatus.BAD_REQUEST, "CLASS_002", "이미 마감된 강의입니다."),
    CLASS_CAPACITY_FULL(HttpStatus.CONFLICT, "CLASS_003", "정원이 초과되었습니다."),
    INVALID_CLASS_STATUS_CHANGE(HttpStatus.BAD_REQUEST, "CLASS_004", "잘못된 상태 전환입니다."),
    CLASS_NOT_APPLY(HttpStatus.BAD_REQUEST, "CLASS_005", "해당 강의는 신청할 수 없습니다."),

    // ENROLLMENTS
    ENROLLMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "ENROLLMENT_001", "수강 신청 정보를 찾을 수 없습니다."),
    ALREADY_ENROLLED(HttpStatus.CONFLICT, "ENROLLMENT_002", "이미 신청한 강의입니다."),
    CANCEL_PERIOD_EXPIRED(HttpStatus.BAD_REQUEST, "ENROLLMENT_003", "취소 가능 기간이 지났습니다."),
    INVALID_ENROLLMENT_STATUS_FOR_CONFIRM(HttpStatus.BAD_REQUEST, "ENROLLMENT_004", "결제 가능한 상태가 아닙니다."),
    ALREADY_CANCELED(HttpStatus.CONFLICT, "ENROLLMENT_005", "이미 취소된 강의입니다."),
    ENROLLMENT_ATTEMPT_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "ENROLLMENT_006", "일일 수강신청 횟수가 한도를 초과하였습니다."),
    WAIT_QUEUE_FULL(HttpStatus.CONFLICT, "ENROLLMENT_007", "정원 및 대기열이 마감되었습니다."),

    // COMMON
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "COMMON_001", "잘못된 요청입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON_002", "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }
}
