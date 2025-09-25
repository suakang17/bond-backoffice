package com.bank.bondbackoffice.domain.service;

import com.bank.bondbackoffice.domain.entity.Transaction;
import com.bank.bondbackoffice.domain.entity.Portfolio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 거래 도메인 서비스 인터페이스
 * 카카오뱅크 채권 백오피스의 채권 거래 관련 핵심 비즈니스 로직
 * 
 * 주요 기능:
 * - 거래 실행 및 확인
 * - 거래 한도 검증
 * - KOFIA 보고 처리
 * - 거래 취소 및 정정
 */
public interface TradingDomainService {
    
    /**
     * 채권 매입 거래 실행
     * @param portfolio 대상 포트폴리오
     * @param quantity 매입 수량
     * @param unitPrice 매입 단가
     * @param platform 거래 플랫폼
     * @param counterparty 거래상대방
     * @return 생성된 거래
     */
    Transaction executeBuyOrder(Portfolio portfolio, Integer quantity, BigDecimal unitPrice, 
                              Transaction.TradingPlatform platform, String counterparty);
    
    /**
     * 채권 매도 거래 실행
     * @param portfolio 대상 포트폴리오
     * @param quantity 매도 수량
     * @param unitPrice 매도 단가
     * @param platform 거래 플랫폼
     * @param counterparty 거래상대방
     * @return 생성된 거래
     */
    Transaction executeSellOrder(Portfolio portfolio, Integer quantity, BigDecimal unitPrice,
                               Transaction.TradingPlatform platform, String counterparty);
    
    /**
     * 거래 확인 처리
     * @param transactionId 거래 ID
     * @return 확인된 거래
     */
    Transaction confirmTransaction(Long transactionId);
    
    /**
     * 거래 취소
     * @param transactionId 거래 ID
     * @param reason 취소 사유
     * @return 취소된 거래
     */
    Transaction cancelTransaction(Long transactionId, String reason);
    
    /**
     * 매도 가능 수량 확인
     * @param portfolioId 포트폴리오 ID
     * @param requestQuantity 요청 수량
     * @return 매도 가능 여부
     */
    boolean canSell(Long portfolioId, Integer requestQuantity);
    
    /**
     * 거래 한도 검증
     * @param customerId 고객 ID
     * @param transactionAmount 거래 금액
     * @return 한도 초과 여부
     */
    boolean isWithinTradingLimit(String customerId, BigDecimal transactionAmount);
    
    /**
     * KOFIA 보고 처리
     * @param transactionId 거래 ID
     * @return 보고 성공 여부
     */
    boolean reportToKofia(Long transactionId);
    
    /**
     * KOFIA 미보고 거래 일괄 처리
     * @return 처리된 거래 수
     */
    int processUnreportedTransactions();
    
    /**
     * 거래 참조번호 생성
     * @param tradeDate 거래일
     * @return 거래 참조번호
     */
    String generateTransactionReference(LocalDate tradeDate);
    
    /**
     * 일일 거래 한도 확인
     * @param customerId 고객 ID
     * @param tradeDate 거래일
     * @return 잔여 한도
     */
    BigDecimal getDailyTradingLimit(String customerId, LocalDate tradeDate);
}
