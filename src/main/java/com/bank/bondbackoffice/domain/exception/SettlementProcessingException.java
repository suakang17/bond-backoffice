package com.bank.bondbackoffice.domain.exception;

/**
 * 정산 처리 예외
 * DVP 정산 과정에서 발생하는 예외
 */
public class SettlementProcessingException extends BondBackofficeException {
    
    public SettlementProcessingException(String message) {
        super(message);
    }
    
    public SettlementProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
    
    public static SettlementProcessingException ksdConnectionFailed(String ksdRef) {
        return new SettlementProcessingException("KSD 연계 실패: " + ksdRef);
    }
    
    public static SettlementProcessingException bokWireConnectionFailed(String bokRef) {
        return new SettlementProcessingException("BOK-Wire+ 연계 실패: " + bokRef);
    }
}
