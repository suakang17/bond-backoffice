package com.bank.bondbackoffice.infrastructure.config.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * LocalDate 범위 검증 어노테이션
 * 시작일이 종료일보다 이전인지 검증
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = LocalDateRangeValidator.class)
@Documented
@Repeatable(ValidLocalDateRange.List.class)
public @interface ValidLocalDateRange {
    
    String message() default "종료일은 시작일보다 늦어야 합니다";
    
    Class<?>[] groups() default {};
    
    Class<? extends Payload>[] payload() default {};
    
    /**
     * 시작일 필드명
     */
    String startDateField() default "startDate";
    
    /**
     * 종료일 필드명
     */
    String endDateField() default "endDate";
    
    /**
     * null 값 허용 여부
     */
    boolean allowNull() default true;
    
    /**
     * 컨테이너 애노테이션 (반복 사용을 위한)
     */
    @Target({ElementType.TYPE})
    @Retention(RetentionPolicy.RUNTIME)
    @Documented
    @interface List {
        ValidLocalDateRange[] value();
    }
}
