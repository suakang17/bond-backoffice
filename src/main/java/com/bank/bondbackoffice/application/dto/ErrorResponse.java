package com.bank.bondbackoffice.application.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 에러 응답 DTO
 * API 호출 시 발생하는 에러에 대한 응답 정보
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErrorResponse {
    
    private String errorCode;
    private String message;
    private String details;
    private String path;
    private LocalDateTime timestamp;
    private List<FieldError> fieldErrors;
    
    /**
     * 필드별 검증 에러 정보
     */
    @Getter @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FieldError {
        private String field;
        private Object rejectedValue;
        private String message;
    }
    
    /**
     * 간단한 에러 응답 생성
     */
    public static ErrorResponse of(String errorCode, String message) {
        return ErrorResponse.builder()
                .errorCode(errorCode)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    /**
     * 상세 에러 응답 생성
     */
    public static ErrorResponse of(String errorCode, String message, String details, String path) {
        return ErrorResponse.builder()
                .errorCode(errorCode)
                .message(message)
                .details(details)
                .path(path)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
