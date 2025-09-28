package com.bank.bondbackoffice.domain.service;

import com.bank.bondbackoffice.application.dto.BondSearchDto;
import com.bank.bondbackoffice.domain.entity.Bond;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 채권 도메인 서비스 인터페이스
 * 카카오뱅크 채권 백오피스의 채권 관련 핵심 비즈니스 로직
 * 
 * 주요 기능:
 * - 채권 등록/인수 로직
 * - 채권 유효성 검증
 * - 만기 처리 로직
 * - 채권 평가 및 등급 관리
 * - 복합 검색 및 필터링
 */
public interface BondDomainService {
    
    /**
     * 새 채권 등록 (발행 또는 인수)
     * @param bond 채권 정보
     * @return 등록된 채권
     */
    Bond registerBond(Bond bond);
    
    /**
     * 채권 유효성 검증
     * @param bond 검증할 채권
     * @return 검증 결과
     */
    boolean validateBond(Bond bond);
    
    /**
     * ISIN 코드 중복 확인
     * @param isinCode ISIN 코드
     * @return 중복 여부 (true: 중복됨)
     */
    boolean isDuplicateIsinCode(String isinCode);
    
    /**
     * 채권 복합 검색
     * @param searchDto 검색 조건
     * @param pageable 페이징 정보
     * @return 검색 결과
     */
    Page<Bond> searchBonds(BondSearchDto searchDto, Pageable pageable);
    
    /**
     * 투자등급 채권 조회
     * @param pageable 페이징 정보
     * @return 투자등급 채권들
     */
    Page<Bond> getInvestmentGradeBonds(Pageable pageable);
    
    /**
     * 만기 임박 채권 조회
     * @param days 임계 일수
     * @param pageable 페이징 정보
     * @return 만기 임박 채권들
     */
    Page<Bond> getBondsNearMaturity(int days, Pageable pageable);
    
    /**
     * 채권 만기 처리 (배치용)
     * @param maturityDate 만기일
     * @return 만기 처리된 채권 수
     */
    int processBondMaturity(LocalDate maturityDate);
    
    /**
     * 채권 이자 계산
     * @param bondId 채권 ID
     * @param principalAmount 원금
     * @param holdingDays 보유일수
     * @return 이자액
     */
    BigDecimal calculateInterest(Long bondId, BigDecimal principalAmount, int holdingDays);
    
    /**
     * 투자등급 채권 필터링
     * @param bonds 채권 목록
     * @return 투자등급 채권들
     */
    List<Bond> filterInvestmentGradeBonds(List<Bond> bonds);
    
    /**
     * 채권 신용등급 업데이트
     * @param bondId 채권 ID
     * @param newRating 새 신용등급
     * @return 업데이트된 채권
     */
    Bond updateCreditRating(Long bondId, String newRating);
    
    /**
     * 만기 임박 채권 알림 대상 조회
     * @param daysThreshold 임계 일수 (예: 30일)
     * @return 알림 대상 채권들
     */
    List<Bond> findBondsNearingMaturity(int daysThreshold);
}
