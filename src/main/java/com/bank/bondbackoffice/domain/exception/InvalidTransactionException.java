package com.bank.bondbackoffice.domain.exception;

/**
 * 유효하지 않은 거래 예외
 * 거래 데이터 검증 실패 시 발생
 */
public class InvalidTransactionException extends BondBackofficeException {
    
    public InvalidTransactionException(String message) {
        super(message);
    }
    
    public InvalidTransactionException(String field, String value) {
        super(String.format("유효하지 않은 거래 데이터: %s = %s", field, value));
    }
}
