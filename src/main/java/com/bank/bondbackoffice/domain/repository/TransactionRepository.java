package com.bank.bondbackoffice.domain.repository;

import com.bank.bondbackoffice.domain.entity.Transaction;
import com.bank.bondbackoffice.domain.entity.Portfolio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 거래 Repository 인터페이스
 * 카카오뱅크 채권 백오피스의 거래 내역 데이터 접근 계층
 * 
 * 주요 기능:
 * - 거래 내역 조회 및 추적
 * - KOFIA 보고 현황 관리
 * - 정산 대상 거래 조회
 * - 거래 통계 및 분석
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    
    /**
     * 거래 참조번호로 조회
     * @param transactionReference 거래 참조번호
     * @return 거래 정보
     */
    Optional<Transaction> findByTransactionReference(String transactionReference);
    
    /**
     * 거래 참조번호 존재 여부 확인
     * @param transactionReference 거래 참조번호
     * @return 존재 여부
     */
    boolean existsByTransactionReference(String transactionReference);
    
    /**
     * 포트폴리오별 거래 내역 조회
     * @param portfolio 포트폴리오
     * @param pageable 페이징 정보
     * @return 해당 포트폴리오 거래 내역
     */
    Page<Transaction> findByPortfolio(Portfolio portfolio, Pageable pageable);
    
    /**
     * 고객별 거래 내역 조회
     * @param customerId 고객 ID
     * @param pageable 페이징 정보
     * @return 고객 거래 내역
     */
    @Query("SELECT t FROM Transaction t JOIN t.portfolio p WHERE p.customerId = :customerId ORDER BY t.executionTime DESC")
    Page<Transaction> findByCustomerId(@Param("customerId") String customerId, Pageable pageable);
    
    /**
     * 계좌번호별 거래 내역 조회
     * @param accountNumber 계좌번호
     * @param pageable 페이징 정보
     * @return 계좌 거래 내역
     */
    @Query("SELECT t FROM Transaction t JOIN t.portfolio p WHERE p.accountNumber = :accountNumber ORDER BY t.executionTime DESC")
    Page<Transaction> findByAccountNumber(@Param("accountNumber") String accountNumber, Pageable pageable);
    
    /**
     * 거래일 범위로 조회
     * @param startDate 시작 거래일
     * @param endDate 종료 거래일
     * @param pageable 페이징 정보
     * @return 해당 기간 거래들
     */
    Page<Transaction> findByTradeDateBetween(LocalDate startDate, LocalDate endDate, Pageable pageable);
    
    /**
     * 정산 대상 거래 조회 (확인 완료, 미정산)
     * @param settlementDate 정산일
     * @return 정산 대상 거래들
     */
    @Query("SELECT t FROM Transaction t WHERE t.settlementDate = :settlementDate AND t.status = 'CONFIRMED' " +
           "AND NOT EXISTS (SELECT 1 FROM Settlement s WHERE s.transaction = t)")
    List<Transaction> findTransactionsForSettlement(@Param("settlementDate") LocalDate settlementDate);
    
    /**
     * KOFIA 미보고 거래 조회 (15분 경과)
     * @param deadline 보고 마감 시간
     * @return KOFIA 미보고 거래들
     */
    @Query("SELECT t FROM Transaction t WHERE t.kofiaReported = false AND t.executionTime < :deadline AND t.status != 'CANCELLED'")
    List<Transaction> findUnreportedTransactionsToKofia(@Param("deadline") LocalDateTime deadline);
    
    /**
     * 거래 유형별 조회
     * @param transactionType 거래 유형
     * @param pageable 페이징 정보
     * @return 해당 유형 거래들
     */
    Page<Transaction> findByTransactionType(Transaction.TransactionType transactionType, Pageable pageable);
    
    /**
     * 거래 상태별 조회
     * @param status 거래 상태
     * @param pageable 페이징 정보
     * @return 해당 상태 거래들
     */
    Page<Transaction> findByStatus(Transaction.TransactionStatus status, Pageable pageable);
    
    /**
     * 고객별 일일 거래 통계
     * @param customerId 고객 ID
     * @param tradeDate 거래일
     * @return [매입금액, 매도금액, 거래건수]
     */
    @Query("SELECT " +
           "SUM(CASE WHEN t.transactionType = 'BUY' THEN t.transactionAmount ELSE 0 END), " +
           "SUM(CASE WHEN t.transactionType = 'SELL' THEN t.transactionAmount ELSE 0 END), " +
           "COUNT(t) " +
           "FROM Transaction t JOIN t.portfolio p " +
           "WHERE p.customerId = :customerId AND t.tradeDate = :tradeDate AND t.status != 'CANCELLED'")
    Object[] getDailyTradingStatsByCustomer(@Param("customerId") String customerId, @Param("tradeDate") LocalDate tradeDate);
    
    /**
     * 플랫폼별 거래 조회
     * @param platform 거래 플랫폼
     * @param tradeDate 거래일
     * @return 해당 플랫폼 거래들
     */
    List<Transaction> findByTradingPlatformAndTradeDate(Transaction.TradingPlatform platform, LocalDate tradeDate);
    
    /**
     * 월별 거래 통계
     * @param year 연도
     * @param month 월
     * @return [총 거래금액, 거래건수, 평균 거래금액]
     */
    @Query("SELECT SUM(t.transactionAmount), COUNT(t), AVG(t.transactionAmount) " +
           "FROM Transaction t WHERE YEAR(t.tradeDate) = :year AND MONTH(t.tradeDate) = :month AND t.status != 'CANCELLED'")
    Object[] getMonthlyTradingStats(@Param("year") int year, @Param("month") int month);
    
    /**
     * 대액 거래 조회 (일정 금액 이상)
     * @param minAmount 최소 거래금액
     * @param tradeDate 거래일
     * @return 대액 거래들
     */
    @Query("SELECT t FROM Transaction t WHERE t.transactionAmount >= :minAmount AND t.tradeDate = :tradeDate " +
           "AND t.status != 'CANCELLED' ORDER BY t.transactionAmount DESC")
    List<Transaction> findLargeTransactions(@Param("minAmount") BigDecimal minAmount, @Param("tradeDate") LocalDate tradeDate);
}
