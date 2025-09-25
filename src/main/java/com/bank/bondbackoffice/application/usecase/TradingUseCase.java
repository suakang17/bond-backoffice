package com.bank.bondbackoffice.application.usecase;

import com.bank.bondbackoffice.application.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 거래 관리 Use Case
 * 카카오뱅크 채권 백오피스의 채권 거래 업무 흐름
 * 
 * 주요 기능:
 * - 매매 거래 실행 및 확인
 * - 거래 내역 조회 및 관리
 * - KOFIA 보고 처리
 * - 거래 한도 관리
 */
public interface TradingUseCase {
    
    /**
     * 채권 매입 주문
     * @param buyOrderDto 매입 주문 정보
     * @return 생성된 거래 정보
     */
    TransactionResponseDto executeBuyOrder(BuyOrderDto buyOrderDto);
    
    /**
     * 채권 매도 주문
     * @param sellOrderDto 매도 주문 정보
     * @return 생성된 거래 정보
     */
    TransactionResponseDto executeSellOrder(SellOrderDto sellOrderDto);
    
    /**
     * 거래 확인 처리
     * @param transactionId 거래 ID
     * @return 확인된 거래 정보
     */
    TransactionResponseDto confirmTransaction(Long transactionId);
    
    /**
     * 거래 취소
     * @param transactionId 거래 ID
     * @param reason 취소 사유
     * @return 취소된 거래 정보
     */
    TransactionResponseDto cancelTransaction(Long transactionId, String reason);
    
    /**
     * 고객별 거래 내역 조회
     * @param customerId 고객 ID
     * @param pageable 페이징 정보
     * @return 거래 내역 목록
     */
    Page<TransactionResponseDto> getTransactionsByCustomer(String customerId, Pageable pageable);
    
    /**
     * 계좌별 거래 내역 조회
     * @param accountNumber 계좌번호
     * @param pageable 페이징 정보
     * @return 거래 내역 목록
     */
    Page<TransactionResponseDto> getTransactionsByAccount(String accountNumber, Pageable pageable);
    
    /**
     * 거래일 범위 조회
     * @param startDate 시작 거래일
     * @param endDate 종료 거래일
     * @param pageable 페이징 정보
     * @return 거래 내역 목록
     */
    Page<TransactionResponseDto> getTransactionsByDateRange(LocalDate startDate, LocalDate endDate, Pageable pageable);
    
    /**
     * 거래 상세 조회
     * @param transactionId 거래 ID
     * @return 거래 상세 정보
     */
    TransactionResponseDto getTransactionById(Long transactionId);
    
    /**
     * 거래 참조번호로 조회
     * @param transactionReference 거래 참조번호
     * @return 거래 정보
     */
    TransactionResponseDto getTransactionByReference(String transactionReference);
    
    /**
     * 매도 가능 수량 확인
     * @param portfolioId 포트폴리오 ID
     * @param requestQuantity 요청 수량
     * @return 매도 가능 여부
     */
    boolean checkSellAvailability(Long portfolioId, Integer requestQuantity);
    
    /**
     * 일일 거래 한도 확인
     * @param customerId 고객 ID
     * @param tradeDate 거래일
     * @return 잔여 한도
     */
    BigDecimal getDailyTradingLimit(String customerId, LocalDate tradeDate);
    
    /**
     * 고객별 일일 거래 통계
     * @param customerId 고객 ID
     * @param tradeDate 거래일
     * @return 일일 거래 통계
     */
    TradingStatsDto getDailyTradingStats(String customerId, LocalDate tradeDate);
    
    /**
     * KOFIA 보고 처리
     * @param transactionId 거래 ID
     * @return 보고 성공 여부
     */
    boolean reportTransactionToKofia(Long transactionId);
    
    /**
     * KOFIA 미보고 거래 일괄 처리
     * @return 처리된 거래 수
     */
    int processUnreportedTransactions();
    
    /**
     * 대액 거래 조회
     * @param minAmount 최소 거래금액
     * @param tradeDate 거래일
     * @return 대액 거래 목록
     */
    Page<TransactionResponseDto> getLargeTransactions(BigDecimal minAmount, LocalDate tradeDate, Pageable pageable);
    
    /**
     * 플랫폼별 거래 현황
     * @param tradeDate 거래일
     * @return 플랫폼별 통계
     */
    Page<Object[]> getTradingStatsByPlatform(LocalDate tradeDate, Pageable pageable);
}
