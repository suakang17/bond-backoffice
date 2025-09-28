package com.bank.bondbackoffice.domain.repository;

import com.bank.bondbackoffice.domain.entity.Portfolio;
import com.bank.bondbackoffice.domain.entity.Bond;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * 포트폴리오 Repository 인터페이스
 * 카카오뱅크 채권 백오피스의 고객 포트폴리오 데이터 접근 계층
 * 
 * 주요 기능:
 * - 고객별 포트폴리오 조회
 * - 계좌별 보유 현황 관리
 * - 포지션 집중도 분석
 * - 평가손익 계산 지원
 */
@Repository
public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {
    
    /**
     * 고객별 포트폴리오 조회
     * @param customerId 고객 ID
     * @param pageable 페이징 정보
     * @return 고객 포트폴리오 목록
     */
    Page<Portfolio> findByCustomerId(String customerId, Pageable pageable);
    
    /**
     * 고객별 활성 포트폴리오 조회 (포지션 보유)
     * @param customerId 고객 ID
     * @return 보유 포지션 목록
     */
    @Query("SELECT p FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0 AND p.status = 'ACTIVE'")
    List<Portfolio> findActivePositionsByCustomerId(@Param("customerId") String customerId);
    
    /**
     * 계좌별 포트폴리오 조회
     * @param accountNumber 계좌번호
     * @return 계좌 포트폴리오 목록
     */
    List<Portfolio> findByAccountNumber(String accountNumber);
    
    /**
     * 특정 고객의 특정 채권 포트폴리오 조회
     * @param customerId 고객 ID
     * @param bondId 채권 ID
     * @param accountNumber 계좌번호
     * @return 포트폴리오 (있다면)
     */
    Optional<Portfolio> findByCustomerIdAndBondIdAndAccountNumber(String customerId, Long bondId, String accountNumber);
    
    /**
     * 특정 채권을 보유한 모든 포트폴리오 조회
     * @param bond 채권
     * @return 해당 채권 보유 포트폴리오들
     */
    List<Portfolio> findByBondAndQuantityGreaterThan(Bond bond, Integer quantity);
    
    /**
     * 고객별 총 평가금액 계산
     * @param customerId 고객 ID
     * @return 총 평가금액 합계
     */
    @Query("SELECT SUM(p.currentValue + p.accruedInterest) FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0")
    BigDecimal getTotalValueByCustomerId(@Param("customerId") String customerId);
    
    /**
     * 고객별 총 투자원금 계산
     * @param customerId 고객 ID
     * @return 총 투자원금 합계
     */
    @Query("SELECT SUM(p.totalPurchaseAmount) FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0")
    BigDecimal getTotalPurchaseAmountByCustomerId(@Param("customerId") String customerId);
    
    /**
     * 고객별 미실현 손익 계산
     * @param customerId 고객 ID
     * @return 미실현 손익 합계
     */
    @Query("SELECT SUM(p.currentValue - p.totalPurchaseAmount) FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0")
    BigDecimal getTotalUnrealizedPnLByCustomerId(@Param("customerId") String customerId);
    
    /**
     * 채권별 보유자 수 조회
     * @param bondId 채권 ID
     * @return 해당 채권 보유자 수
     */
    @Query("SELECT COUNT(DISTINCT p.customerId) FROM Portfolio p WHERE p.bond.id = :bondId AND p.quantity > 0")
    Long countHoldersByBondId(@Param("bondId") Long bondId);
    
    /**
     * 채권별 총 보유 수량 조회
     * @param bondId 채권 ID
     * @return 해당 채권 총 보유 수량
     */
    @Query("SELECT SUM(p.quantity) FROM Portfolio p WHERE p.bond.id = :bondId AND p.quantity > 0")
    Long getTotalQuantityByBondId(@Param("bondId") Long bondId);
    
    /**
     * 집중도 상위 포트폴리오 조회 (리스크 관리용)
     * @param customerId 고객 ID
     * @param minPercentage 최소 비중 (예: 0.1 = 10%)
     * @return 집중도 높은 포지션들
     */
    @Query("SELECT p FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0 " +
           "AND (p.currentValue + p.accruedInterest) / " +
           "(SELECT SUM(p2.currentValue + p2.accruedInterest) FROM Portfolio p2 WHERE p2.customerId = :customerId AND p2.quantity > 0) >= :minPercentage")
    List<Portfolio> findConcentratedPositions(@Param("customerId") String customerId, @Param("minPercentage") BigDecimal minPercentage);
    
    /**
     * 만기 임박 포지션 조회 (30일 이내)
     * @param customerId 고객 ID
     * @return 만기 임박 포지션들
     */
    @Query("SELECT p FROM Portfolio p JOIN p.bond b WHERE p.customerId = :customerId AND p.quantity > 0 " +
           "AND b.maturityDate BETWEEN CURRENT_DATE AND :endDate AND b.status = 'ACTIVE'")
    List<Portfolio> findPositionsNearMaturity(@Param("customerId") String customerId, 
                                            @Param("endDate") java.time.LocalDate endDate);
    
    /**
     * 수익률 상위 포지션 조회
     * @param customerId 고객 ID
     * @param pageable 페이징 정보
     * @return 수익률 높은 순 포지션들
     */
    @Query("SELECT p FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0 " +
           "ORDER BY (p.currentValue - p.totalPurchaseAmount) / p.totalPurchaseAmount DESC")
    Page<Portfolio> findTopPerformingPositions(@Param("customerId") String customerId, Pageable pageable);
    
    /**
     * 채권 종류별 포트폴리오 분포
     * @param customerId 고객 ID
     * @return 채권 종류별 보유 현황
     */
    @Query("SELECT p.bond.bondType, SUM(p.currentValue + p.accruedInterest), COUNT(p) FROM Portfolio p " +
           "WHERE p.customerId = :customerId AND p.quantity > 0 GROUP BY p.bond.bondType")
    List<Object[]> getPortfolioDistributionByBondType(@Param("customerId") String customerId);
    
    /**
     * 신용등급별 포트폴리오 분포
     * @param customerId 고객 ID
     * @return 신용등급별 보유 현황
     */
    @Query("SELECT p.bond.creditRating, SUM(p.currentValue + p.accruedInterest), COUNT(p) FROM Portfolio p " +
           "WHERE p.customerId = :customerId AND p.quantity > 0 AND p.bond.creditRating IS NOT NULL " +
           "GROUP BY p.bond.creditRating ORDER BY p.bond.creditRating")
    List<Object[]> getPortfolioDistributionByCreditRating(@Param("customerId") String customerId);
    
    /**
     * 만기별 포트폴리오 분포 (듀레이션 분석용)
     * @param customerId 고객 ID
     * @return 만기별 보유 현황
     */
    @Query("SELECT " +
           "CASE " +
           "  WHEN DATEDIFF(p.bond.maturityDate, CURRENT_DATE) <= 365 THEN '1년 이하' " +
           "  WHEN DATEDIFF(p.bond.maturityDate, CURRENT_DATE) <= 1095 THEN '1-3년' " +
           "  WHEN DATEDIFF(p.bond.maturityDate, CURRENT_DATE) <= 1825 THEN '3-5년' " +
           "  WHEN DATEDIFF(p.bond.maturityDate, CURRENT_DATE) <= 3650 THEN '5-10년' " +
           "  ELSE '10년 초과' " +
           "END as maturityBucket, " +
           "SUM(p.currentValue + p.accruedInterest), COUNT(p) " +
           "FROM Portfolio p WHERE p.customerId = :customerId AND p.quantity > 0 " +
           "GROUP BY maturityBucket ORDER BY MIN(p.bond.maturityDate)")
    List<Object[]> getPortfolioDistributionByMaturity(@Param("customerId") String customerId);
    
    /**
     * 계좌별 통계
     * @param accountNumber 계좌번호
     * @return 계좌 총 평가금액, 총 투자원금
     */
    @Query("SELECT SUM(p.currentValue + p.accruedInterest), SUM(p.totalPurchaseAmount), COUNT(p) " +
           "FROM Portfolio p WHERE p.accountNumber = :accountNumber AND p.quantity > 0")
    Object[] getAccountSummary(@Param("accountNumber") String accountNumber);
    
    /**
     * 비활성 포트폴리오 정리용 (포지션 없는 것들)
     * @return 정리 대상 포트폴리오들
     */
    @Query("SELECT p FROM Portfolio p WHERE p.quantity = 0 AND p.status = 'ACTIVE' " +
           "AND p.updatedAt < :cutoffDate")
    List<Portfolio> findInactivePortfoliosForCleanup(@Param("cutoffDate") java.time.LocalDateTime cutoffDate);
}
