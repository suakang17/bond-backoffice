package com.bank.bondbackoffice.domain.exception;

/**
 * 잔고 부족 예외
 * 매도 시 보유 수량보다 많은 수량을 매도하려 할 때 발생
 */
public class InsufficientBalanceException extends BondBackofficeException {
    
    public InsufficientBalanceException(String message) {
        super(message);
    }
    
    public InsufficientBalanceException(Integer requestQuantity, Integer availableQuantity) {
        super(String.format("요청 수량(%d)이 보유 수량(%d)을 초과합니다.", requestQuantity, availableQuantity));
    }
}
