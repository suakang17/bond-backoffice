package com.bank.bondbackoffice.domain.repository;

import com.bank.bondbackoffice.domain.entity.Bond;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 채권 Repository 인터페이스
 * 카카오뱅크 채권 백오피스의 채권 데이터 접근 계층
 * 
 * 주요 기능:
 * - ISIN 코드 기반 조회 (고유 식별)
 * - 발행자별, 만기일별 조회
 * - 투자등급 채권 필터링
 * - 활성 채권 조회 (거래 가능)
 */
@Repository
public interface BondRepository extends JpaRepository<Bond, Long> {
    
    /**
     * ISIN 코드로 채권 조회
     * @param isinCode ISIN 코드 (유니크)
     * @return 채권 정보
     */
    Optional<Bond> findByIsinCode(String isinCode);
    
    /**
     * ISIN 코드 존재 여부 확인
     * @param isinCode ISIN 코드
     * @return 존재 여부
     */
    boolean existsByIsinCode(String isinCode);
    
    /**
     * 발행자별 채권 목록 조회
     * @param issuer 발행자
     * @param pageable 페이징 정보
     * @return 채권 목록
     */
    Page<Bond> findByIssuerContainingIgnoreCase(String issuer, Pageable pageable);
    
    /**
     * 채권 종류별 조회
     * @param bondType 채권 종류
     * @param pageable 페이징 정보
     * @return 채권 목록
     */
    Page<Bond> findByBondType(Bond.BondType bondType, Pageable pageable);
    
    /**
     * 발행자와 채권 종류로 조회
     * @param issuer 발행자
     * @param bondType 채권 종류
     * @param pageable 페이징 정보
     * @return 해당 조건 채권들
     */
    Page<Bond> findByIssuerAndBondType(String issuer, Bond.BondType bondType, Pageable pageable);
    
    /**
     * 만기일과 상태로 채권 조회
     * @param maturityDate 만기일
     * @param status 채권 상태
     * @return 해당 조건 채권들
     */
    List<Bond> findByMaturityDateAndStatus(LocalDate maturityDate, Bond.BondStatus status);
    
    /**
     * 만기일 범위와 상태로 채권 조회
     * @param startDate 시작일
     * @param endDate 종료일
     * @param status 채권 상태
     * @param pageable 페이징 정보
     * @return 해당 조건 채권들
     */
    Page<Bond> findByMaturityDateBetweenAndStatus(LocalDate startDate, LocalDate endDate, 
                                                 Bond.BondStatus status, Pageable pageable);
    
    /**
     * 만기일 범위와 상태로 채권 조회 (List 반환)
     * @param startDate 시작일
     * @param endDate 종료일
     * @param status 채권 상태
     * @return 해당 조건 채권들
     */
    List<Bond> findByMaturityDateBetweenAndStatus(LocalDate startDate, LocalDate endDate, 
                                                 Bond.BondStatus status);
    
    /**
     * 만기일 범위로 채권 조회
     * @param startDate 시작일
     * @param endDate 종료일
     * @param pageable 페이징 정보
     * @return 해당 기간 만기 채권들
     */
    Page<Bond> findByMaturityDateBetween(LocalDate startDate, LocalDate endDate, Pageable pageable);
    
    /**
     * 만기 임박 채권 조회 (30일 이내)
     * @param currentDate 기준일
     * @param pageable 페이징 정보
     * @return 만기 임박 채권들
     */
    @Query("SELECT b FROM Bond b WHERE b.maturityDate BETWEEN :currentDate AND :endDate AND b.status = 'ACTIVE'")
    Page<Bond> findBondsNearMaturity(@Param("currentDate") LocalDate currentDate, 
                                    @Param("endDate") LocalDate endDate, 
                                    Pageable pageable);
    
    /**
     * 정부채 조회 (무위험 자산)
     * @param pageable 페이징 정보
     * @return 정부채 목록
     */
    @Query("SELECT b FROM Bond b WHERE b.bondType = 'GOVERNMENT' AND b.status = 'ACTIVE' ORDER BY b.maturityDate ASC")
    Page<Bond> findGovernmentBonds(Pageable pageable);
    
    /**
     * 투자등급 채권 조회 (BBB- 이상)
     * @param pageable 페이징 정보
     * @return 투자등급 채권 목록
     */
    @Query("SELECT b FROM Bond b WHERE b.creditRating IN ('AAA', 'AA+', 'AA', 'AA-', 'A+', 'A', 'A-', 'BBB+', 'BBB', 'BBB-') AND b.status = 'ACTIVE'")
    Page<Bond> findInvestmentGradeBonds(Pageable pageable);
    
    /**
     * 쿠폰율 범위로 채권 조회
     * @param minRate 최소 쿠폰율
     * @param maxRate 최대 쿠폰율
     * @return 해당 쿠폰율 범위 채권들
     */
    List<Bond> findByCouponRateBetween(java.math.BigDecimal minRate, java.math.BigDecimal maxRate);
    
    /**
     * 상장 채권 조회 (KRX 거래 가능)
     * @param isListed 상장 여부
     * @param status 채권 상태
     * @return 상장 채권 목록
     */
    List<Bond> findByIsListedAndStatus(Boolean isListed, Bond.BondStatus status);
    
    /**
     * 채권명으로 검색 (Like 검색)
     * @param bondName 채권명 키워드
     * @param pageable 페이징 정보
     * @return 검색 결과
     */
    Page<Bond> findByBondNameContainingIgnoreCase(String bondName, Pageable pageable);
    
    /**
     * 발행자와 채권 종류로 조회
     * @param issuer 발행자
     * @param bondType 채권 종류
     * @return 해당 조건 채권들
     */
    List<Bond> findByIssuerAndBondType(String issuer, Bond.BondType bondType);
    
    /**
     * 오늘 만료되는 채권 조회 (만기 처리용)
     * @param maturityDate 만기일
     * @return 오늘 만료 채권들
     */
    @Query("SELECT b FROM Bond b WHERE b.maturityDate = :maturityDate AND b.status = 'ACTIVE'")
    List<Bond> findBondsMaturityToday(@Param("maturityDate") LocalDate maturityDate);
    
    /**
     * 채권 통계 - 발행자별 채권 수
     * @return 발행자별 채권 수 통계
     */
    @Query("SELECT b.issuer, COUNT(b) FROM Bond b WHERE b.status = 'ACTIVE' GROUP BY b.issuer ORDER BY COUNT(b) DESC")
    List<Object[]> countByIssuer();
    
    /**
     * 채권 통계 - 종류별 채권 수
     * @return 종류별 채권 수 통계
     */
    @Query("SELECT b.bondType, COUNT(b) FROM Bond b WHERE b.status = 'ACTIVE' GROUP BY b.bondType")
    List<Object[]> countByBondType();
    
    /**
     * 채권 통계 - 평균 쿠폰율
     * @param bondType 채권 종류
     * @return 해당 종류 평균 쿠폰율
     */
    @Query("SELECT AVG(b.couponRate) FROM Bond b WHERE b.bondType = :bondType AND b.status = 'ACTIVE'")
    java.math.BigDecimal findAverageCouponRateByType(@Param("bondType") Bond.BondType bondType);
}
