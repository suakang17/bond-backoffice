package com.bank.bondbackoffice.infrastructure.config.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;
import java.math.BigDecimal;

/**
 * 쿠폰율 비즈니스 규칙 검증기
 * - 정부채: 0% ~ 8%
 * - 회사채: 0.5% ~ 20%
 * - 지방채: 0.5% ~ 12%
 * - 금융채: 0.5% ~ 15%
 */
public class CouponRateValidator implements ConstraintValidator<ValidCouponRate, Object> {
    
    private String couponRateField;
    private String bondTypeField;
    
    @Override
    public void initialize(ValidCouponRate constraintAnnotation) {
        this.couponRateField = constraintAnnotation.couponRateField();
        this.bondTypeField = constraintAnnotation.bondTypeField();
    }
    
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        try {
            BigDecimal couponRate = getFieldValue(value, couponRateField);
            String bondType = getFieldValue(value, bondTypeField);
            
            if (couponRate == null || bondType == null) {
                return true; // null 검증은 @NotNull에서 처리
            }
            
            boolean isValid = validateCouponRateByBondType(couponRate, bondType);
            
            if (!isValid) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                    String.format("%s 채권의 쿠폰율 범위를 벗어났습니다", getBondTypeDescription(bondType))
                ).addConstraintViolation();
            }
            
            return isValid;
            
        } catch (Exception e) {
            return false;
        }
    }
    
    private boolean validateCouponRateByBondType(BigDecimal couponRate, String bondType) {
        return switch (bondType.toUpperCase()) {
            case "GOVERNMENT" -> 
                couponRate.compareTo(BigDecimal.ZERO) >= 0 && 
                couponRate.compareTo(new BigDecimal("0.08")) <= 0; // 0% ~ 8%
            
            case "CORPORATE" -> 
                couponRate.compareTo(new BigDecimal("0.005")) >= 0 && 
                couponRate.compareTo(new BigDecimal("0.20")) <= 0; // 0.5% ~ 20%
            
            case "MUNICIPAL" -> 
                couponRate.compareTo(new BigDecimal("0.005")) >= 0 && 
                couponRate.compareTo(new BigDecimal("0.12")) <= 0; // 0.5% ~ 12%
            
            case "FINANCIAL" -> 
                couponRate.compareTo(new BigDecimal("0.005")) >= 0 && 
                couponRate.compareTo(new BigDecimal("0.15")) <= 0; // 0.5% ~ 15%
            
            default -> false;
        };
    }
    
    private String getBondTypeDescription(String bondType) {
        return switch (bondType.toUpperCase()) {
            case "GOVERNMENT" -> "국채";
            case "CORPORATE" -> "회사채";
            case "MUNICIPAL" -> "지방채";
            case "FINANCIAL" -> "금융채";
            default -> bondType;
        };
    }
    
    @SuppressWarnings("unchecked")
    private <T> T getFieldValue(Object object, String fieldName) throws Exception {
        Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return (T) field.get(object);
    }
}
