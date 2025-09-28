package com.bank.bondbackoffice.infrastructure.config.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;
import java.time.LocalDate;

/**
 * LocalDate 범위 검증기
 */
public class LocalDateRangeValidator implements ConstraintValidator<ValidLocalDateRange, Object> {
    
    private String startDateField;
    private String endDateField;
    private boolean allowNull;
    private String message;
    
    @Override
    public void initialize(ValidLocalDateRange constraintAnnotation) {
        this.startDateField = constraintAnnotation.startDateField();
        this.endDateField = constraintAnnotation.endDateField();
        this.allowNull = constraintAnnotation.allowNull();
        this.message = constraintAnnotation.message();
    }
    
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        try {
            LocalDate startDate = getFieldValue(value, startDateField);
            LocalDate endDate = getFieldValue(value, endDateField);
            
            // null 값 처리
            if (startDate == null || endDate == null) {
                return allowNull;
            }
            
            // 날짜 범위 검증
            boolean isValid = !startDate.isAfter(endDate);
            
            if (!isValid) {
                // 커스텀 에러 메시지 설정
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(message)
                       .addConstraintViolation();
            }
            
            return isValid;
            
        } catch (Exception e) {
            return false;
        }
    }
    
    private LocalDate getFieldValue(Object object, String fieldName) throws Exception {
        Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return (LocalDate) field.get(object);
    }
}
