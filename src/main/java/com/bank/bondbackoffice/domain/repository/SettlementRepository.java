package com.bank.bondbackoffice.domain.repository;

import com.bank.bondbackoffice.domain.entity.Settlement;
import com.bank.bondbackoffice.domain.entity.Transaction;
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
 * 정산 Repository 인터페이스
 * 카카오뱅크 채권 백오피스의 DVP 정산 데이터 접근 계층
 * 
 * 주요 기능:
 * - DVP 정산 현황 관리
 * - KSD/BOK-Wire+ 연계 추적
 * - 정산 실패 및 재처리 관리
 * - 정산 통계 및 성과 분석
 */
@Repository
public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    
    /**
     * 거래별 정산 정보 조회
     * @param transaction 거래
     * @return 정산 정보
     */
    Optional<Settlement> findByTransaction(Transaction transaction);
    
    /**
     * KSD 참조번호로 조회
     * @param ksdReferenceNumber KSD 참조번호
     * @return 정산 정보
     */
    Optional<Settlement> findByKsdReferenceNumber(String ksdReferenceNumber);
    
    /**
     * BOK-Wire+ 참조번호로 조회
     * @param bokWireReference BOK-Wire+ 참조번호
     * @return 정산 정보
     */
    Optional<Settlement> findByBokWireReference(String bokWireReference);
    
    /**
     * 정산일별 정산 현황 조회
     * @param settlementDate 정산일
     * @param pageable 페이징 정보
     * @return 해당일 정산 목록
     */
    Page<Settlement> findBySettlementDate(LocalDate settlementDate, Pageable pageable);
    
    /**
     * 정산 상태별 조회
     * @param status 정산 상태
     * @param pageable 페이징 정보
     * @return 해당 상태 정산들
     */
    Page<Settlement> findByStatus(Settlement.SettlementStatus status, Pageable pageable);
    
    /**
     * 정산 처리 대기 목록 조회
     * @param settlementDate 정산일
     * @return 처리 대기 정산들
     */
    @Query("SELECT s FROM Settlement s WHERE s.settlementDate <= :settlementDate AND s.status = 'PENDING' ORDER BY s.settlementDate, s.createdAt")
    List<Settlement> findPendingSettlementsForProcessing(@Param("settlementDate") LocalDate settlementDate);
    
    /**
     * 정산 실패 목록 조회 (재처리 대상)
     * @return 재처리 가능한 실패 정산들
     */
    @Query("SELECT s FROM Settlement s WHERE s.status = 'FAILED' AND s.retryCount < 3 ORDER BY s.lastRetryAt ASC NULLS FIRST")
    List<Settlement> findFailedSettlementsForRetry();
    
    /**
     * 정산 지연 목록 조회 (SLA 위반)
     * @param cutoffTime 처리 마감 시간
     * @return 지연 정산들
     */
    @Query("SELECT s FROM Settlement s WHERE s.status = 'PROCESSING' AND s.processingStartedAt < :cutoffTime")
    List<Settlement> findDelayedSettlements(@Param("cutoffTime") LocalDateTime cutoffTime);
    
    /**
     * 일별 정산 통계
     * @param settlementDate 정산일
     * @return [총 정산건수, 완료건수, 실패건수, 총 정산금액]
     */
    @Query("SELECT " +
           "COUNT(s), " +
           "SUM(CASE WHEN s.status = 'COMPLETED' THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN s.status = 'FAILED' THEN 1 ELSE 0 END), " +
           "SUM(s.netSettlementAmount) " +
           "FROM Settlement s WHERE s.settlementDate = :settlementDate")
    Object[] getDailySettlementStats(@Param("settlementDate") LocalDate settlementDate);
    
    /**
     * 월별 정산 성과 통계
     * @param year 연도
     * @param month 월
     * @return [성공률, 평균 처리시간, 총 수수료]
     */
    @Query("SELECT " +
           "CAST(SUM(CASE WHEN s.status = 'COMPLETED' THEN 1 ELSE 0 END) AS DOUBLE) / COUNT(s) * 100, " +
           "AVG(TIMESTAMPDIFF(MINUTE, s.processingStartedAt, s.completedAt)), " +
           "SUM(s.ksdFee) " +
           "FROM Settlement s WHERE YEAR(s.settlementDate) = :year AND MONTH(s.settlementDate) = :month")
    Object[] getMonthlySettlementPerformance(@Param("year") int year, @Param("month") int month);
    
    /**
     * DVP 상태별 정산 현황
     * @param settlementDate 정산일
     * @return 증권/자금 이동 상태별 현황
     */
    @Query("SELECT s.deliveryStatus, s.paymentStatus, COUNT(s) FROM Settlement s " +
           "WHERE s.settlementDate = :settlementDate GROUP BY s.deliveryStatus, s.paymentStatus")
    List<Object[]> getDvpStatusBreakdown(@Param("settlementDate") LocalDate settlementDate);
    
    /**
     * 정산 금액 범위별 조회
     * @param minAmount 최소 정산금액
     * @param maxAmount 최대 정산금액
     * @param settlementDate 정산일
     * @return 해당 금액 범위 정산들
     */
    List<Settlement> findByNetSettlementAmountBetweenAndSettlementDate(
        BigDecimal minAmount, BigDecimal maxAmount, LocalDate settlementDate);
    
    /**
     * 고객별 정산 현황 조회
     * @param customerId 고객 ID
     * @param startDate 시작일
     * @param endDate 종료일
     * @return 고객 정산 현황
     */
    @Query("SELECT s FROM Settlement s JOIN s.transaction t JOIN t.portfolio p " +
           "WHERE p.customerId = :customerId AND s.settlementDate BETWEEN :startDate AND :endDate " +
           "ORDER BY s.settlementDate DESC")
    List<Settlement> findByCustomerIdAndDateRange(@Param("customerId") String customerId, 
                                                @Param("startDate") LocalDate startDate, 
                                                @Param("endDate") LocalDate endDate);
    
    /**
     * 재처리 횟수별 정산 조회
     * @param retryCount 재처리 횟수
     * @return 해당 재처리 횟수 정산들
     */
    List<Settlement> findByRetryCount(Integer retryCount);
    
    /**
     * 처리 시간 초과 정산 조회 (2시간 이상)
     * @return 장기 처리 정산들
     */
    @Query("SELECT s FROM Settlement s WHERE s.status = 'COMPLETED' " +
           "AND TIMESTAMPDIFF(HOUR, s.processingStartedAt, s.completedAt) >= 2")
    List<Settlement> findLongRunningSettlements();
    
    /**
     * 정산 완료율 조회 (일별)
     * @param startDate 시작일
     * @param endDate 종료일
     * @return 일별 완료율 통계
     */
    @Query("SELECT s.settlementDate, " +
           "CAST(SUM(CASE WHEN s.status = 'COMPLETED' THEN 1 ELSE 0 END) AS DOUBLE) / COUNT(s) * 100 " +
           "FROM Settlement s WHERE s.settlementDate BETWEEN :startDate AND :endDate " +
           "GROUP BY s.settlementDate ORDER BY s.settlementDate")
    List<Object[]> getSettlementCompletionRate(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    /**
     * KSD 수수료 통계 (월별)
     * @param year 연도
     * @param month 월
     * @return 총 KSD 수수료, 평균 수수료율
     */
    @Query("SELECT SUM(s.ksdFee), AVG(s.ksdFee / s.settlementAmount * 100) FROM Settlement s " +
           "WHERE YEAR(s.settlementDate) = :year AND MONTH(s.settlementDate) = :month AND s.status = 'COMPLETED'")
    Object[] getMonthlyKsdFeeStats(@Param("year") int year, @Param("month") int month);
    
    /**
     * 정산 실패 사유별 통계
     * @param startDate 시작일
     * @param endDate 종료일
     * @return 실패 사유별 현황
     */
    @Query("SELECT s.failureReason, COUNT(s) FROM Settlement s " +
           "WHERE s.status = 'FAILED' AND s.settlementDate BETWEEN :startDate AND :endDate " +
           "AND s.failureReason IS NOT NULL GROUP BY s.failureReason ORDER BY COUNT(s) DESC")
    List<Object[]> getFailureReasonStats(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    /**
     * 대용량 정산 조회 (100억 이상)
     * @param minAmount 최소 정산금액
     * @param settlementDate 정산일
     * @return 대용량 정산들
     */
    @Query("SELECT s FROM Settlement s WHERE s.netSettlementAmount >= :minAmount AND s.settlementDate = :settlementDate " +
           "ORDER BY s.netSettlementAmount DESC")
    List<Settlement> findLargeSettlements(@Param("minAmount") BigDecimal minAmount, @Param("settlementDate") LocalDate settlementDate);
}
