package com.bank.bondbackoffice.infrastructure.config.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * 쿠폰율 유효성 검증 어노테이션
 * 채권 종류에 따른 쿠폰율 범위 검증
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CouponRateValidator.class)
@Documented
public @interface ValidCouponRate {
    
    String message() default "채권 종류에 적합하지 않은 쿠폰율입니다";
    
    Class<?>[] groups() default {};
    
    Class<? extends Payload>[] payload() default {};
    
    /**
     * 쿠폰율 필드명
     */
    String couponRateField() default "couponRate";
    
    /**
     * 채권 종류 필드명
     */
    String bondTypeField() default "bondType";
}
