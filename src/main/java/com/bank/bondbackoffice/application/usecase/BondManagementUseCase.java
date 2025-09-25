package com.bank.bondbackoffice.application.usecase;

import com.bank.bondbackoffice.application.dto.BondCreateDto;
import com.bank.bondbackoffice.application.dto.BondResponseDto;
import com.bank.bondbackoffice.application.dto.BondSearchDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 채권 관리 Use Case
 * 카카오뱅크 채권 백오피스의 채권 관리 업무 흐름
 * 
 * 주요 기능:
 * - 채권 등록 및 조회
 * - 채권 검색 및 필터링  
 * - 만기 관리 및 배치 처리
 * - 채권 통계 및 분석
 */
public interface BondManagementUseCase {
    
    /**
     * 새 채권 등록
     * @param createDto 채권 생성 정보
     * @return 등록된 채권 정보
     */
    BondResponseDto registerBond(BondCreateDto createDto);
    
    /**
     * 채권 상세 조회
     * @param bondId 채권 ID
     * @return 채권 상세 정보
     */
    BondResponseDto getBondById(Long bondId);
    
    /**
     * ISIN 코드로 채권 조회
     * @param isinCode ISIN 코드
     * @return 채권 정보
     */
    BondResponseDto getBondByIsinCode(String isinCode);
    
    /**
     * 채권 검색 (복합 조건)
     * @param searchDto 검색 조건
     * @param pageable 페이징 정보
     * @return 검색 결과
     */
    Page<BondResponseDto> searchBonds(BondSearchDto searchDto, Pageable pageable);
    
    /**
     * 발행자별 채권 조회
     * @param issuer 발행자
     * @param pageable 페이징 정보
     * @return 발행자 채권 목록
     */
    Page<BondResponseDto> getBondsByIssuer(String issuer, Pageable pageable);
    
    /**
     * 투자등급 채권 조회
     * @param pageable 페이징 정보
     * @return 투자등급 채권 목록
     */
    Page<BondResponseDto> getInvestmentGradeBonds(Pageable pageable);
    
    /**
     * 만기 임박 채권 조회
     * @param days 임계 일수
     * @param pageable 페이징 정보
     * @return 만기 임박 채권 목록
     */
    Page<BondResponseDto> getBondsNearMaturity(int days, Pageable pageable);
    
    /**
     * 채권 신용등급 업데이트
     * @param bondId 채권 ID
     * @param newRating 새 신용등급
     * @return 업데이트된 채권 정보
     */
    BondResponseDto updateCreditRating(Long bondId, String newRating);
    
    /**
     * 채권 만기 배치 처리
     * @param maturityDate 만기일
     * @return 처리 결과 (처리된 채권 수)
     */
    int processBondMaturity(LocalDate maturityDate);
    
    /**
     * 채권 이자 계산
     * @param bondId 채권 ID
     * @param principalAmount 원금
     * @param holdingDays 보유일수
     * @return 이자액
     */
    BigDecimal calculateBondInterest(Long bondId, BigDecimal principalAmount, int holdingDays);
    
    /**
     * 채권 통계 - 발행자별 분포
     * @return 발행자별 채권 수 통계
     */
    List<Object[]> getBondDistributionByIssuer();
    
    /**
     * 채권 통계 - 종류별 분포
     * @return 종류별 채권 수 통계
     */
    List<Object[]> getBondDistributionByType();
    
    /**
     * 채권 통계 - 평균 쿠폰율
     * @param bondType 채권 종류
     * @return 평균 쿠폰율
     */
    BigDecimal getAverageCouponRate(String bondType);
}
