package com.bank.bondbackoffice.infrastructure.config.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;
import java.math.BigDecimal;

/**
 * 거래 금액 비즈니스 규칙 검증기
 * - 최소 거래 금액: 100만원 (개인투자자 보호)
 * - 최대 거래 금액: 100억원 (리스크 관리)
 * - 거래 단위: 액면가(10,000원)의 배수
 */
public class TradingAmountValidator implements ConstraintValidator<ValidTradingAmount, Object> {
    
    private static final BigDecimal FACE_VALUE = new BigDecimal("10000"); // 한국 채권 표준 액면가
    
    private String quantityField;
    private String unitPriceField;
    private long minAmount;
    private long maxAmount;
    
    @Override
    public void initialize(ValidTradingAmount constraintAnnotation) {
        this.quantityField = constraintAnnotation.quantityField();
        this.unitPriceField = constraintAnnotation.unitPriceField();
        this.minAmount = constraintAnnotation.minAmount();
        this.maxAmount = constraintAnnotation.maxAmount();
    }
    
    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        try {
            Integer quantity = getFieldValue(value, quantityField);
            BigDecimal unitPrice = getFieldValue(value, unitPriceField);
            
            if (quantity == null || unitPrice == null) {
                return true; // null 검증은 @NotNull에서 처리
            }
            
            // 거래 총액 계산
            BigDecimal totalAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));
            
            // 최소 거래 금액 검증
            if (totalAmount.compareTo(BigDecimal.valueOf(minAmount)) < 0) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                    String.format("최소 거래 금액은 %,d원입니다", minAmount)
                ).addConstraintViolation();
                return false;
            }
            
            // 최대 거래 금액 검증
            if (totalAmount.compareTo(BigDecimal.valueOf(maxAmount)) > 0) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                    String.format("최대 거래 금액은 %,d원입니다", maxAmount)
                ).addConstraintViolation();
                return false;
            }
            
            // 거래 단위 검증 (액면가의 배수)
            BigDecimal unitAmountRemainder = unitPrice.remainder(FACE_VALUE);
            if (unitAmountRemainder.compareTo(BigDecimal.ZERO) != 0) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(
                    "거래 단가는 액면가(10,000원)의 배수여야 합니다"
                ).addConstraintViolation();
                return false;
            }
            
            return true;
            
        } catch (Exception e) {
            return false;
        }
    }
    
    @SuppressWarnings("unchecked")
    private <T> T getFieldValue(Object object, String fieldName) throws Exception {
        Field field = object.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return (T) field.get(object);
    }
}
