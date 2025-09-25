package com.bank.bondbackoffice.domain.exception;

/**
 * 채권 백오피스 기본 예외 클래스
 * 모든 비즈니스 예외의 상위 클래스
 */
public abstract class BondBackofficeException extends RuntimeException {
    
    protected BondBackofficeException(String message) {
        super(message);
    }
    
    protected BondBackofficeException(String message, Throwable cause) {
        super(message, cause);
    }
}
