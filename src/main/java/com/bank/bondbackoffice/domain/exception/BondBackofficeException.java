package com.bank.bondbackoffice.domain.exception;

/**
 * 채권 백오피스 기본 예외 클래스
 * 모든 비즈니스 예외의 상위 클래스
 */
public class BondBackofficeException extends RuntimeException {
    
    public BondBackofficeException(String message) {
        super(message);
    }
    
    public BondBackofficeException(String message, Throwable cause) {
        super(message, cause);
    }
}