package com.bank.bondbackoffice.infrastructure.config.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * 거래 금액 유효성 검증 어노테이션
 * 최소 거래 단위, 최대 거래 한도 검증
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TradingAmountValidator.class)
@Documented
public @interface ValidTradingAmount {
    
    String message() default "거래 금액이 유효하지 않습니다";
    
    Class<?>[] groups() default {};
    
    Class<? extends Payload>[] payload() default {};
    
    /**
     * 수량 필드명
     */
    String quantityField() default "quantity";
    
    /**
     * 단가 필드명
     */
    String unitPriceField() default "unitPrice";
    
    /**
     * 최소 거래 금액 (KRW)
     */
    long minAmount() default 1_000_000L; // 100만원
    
    /**
     * 최대 거래 금액 (KRW) 
     */
    long maxAmount() default 10_000_000_000L; // 100억원
}
