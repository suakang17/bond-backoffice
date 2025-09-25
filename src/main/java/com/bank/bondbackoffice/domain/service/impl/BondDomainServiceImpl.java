package com.bank.bondbackoffice.domain.service.impl;

import com.bank.bondbackoffice.domain.entity.Bond;
import com.bank.bondbackoffice.domain.exception.InvalidTransactionException;
import com.bank.bondbackoffice.domain.repository.BondRepository;
import com.bank.bondbackoffice.domain.service.BondDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 채권 도메인 서비스 구현체
 * 카카오뱅크 채권 백오피스의 채권 관련 비즈니스 로직 구현
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BondDomainServiceImpl implements BondDomainService {
    
    private final BondRepository bondRepository;
    
    @Override
    public Bond registerBond(Bond bond) {
        log.info("채권 등록 시작: ISIN={}, 발행자={}", bond.getIsinCode(), bond.getIssuer());
        
        // 1. 채권 유효성 검증
        if (!validateBond(bond)) {
            throw new InvalidTransactionException("채권 정보가 유효하지 않습니다: " + bond.getIsinCode());
        }
        
        // 2. ISIN 코드 중복 확인
        if (isDuplicateIsinCode(bond.getIsinCode())) {
            throw new InvalidTransactionException("이미 등록된 ISIN 코드입니다: " + bond.getIsinCode());
        }
        
        // 3. 기본값 설정
        if (bond.getFaceValue() == null) {
            bond.setFaceValue(new BigDecimal("10000.00")); // 한국 표준 액면가
        }
        
        if (bond.getStatus() == null) {
            bond.setStatus(Bond.BondStatus.ACTIVE);
        }
        
        // 4. 채권 저장
        Bond savedBond = bondRepository.save(bond);
        
        log.info("채권 등록 완료: ID={}, ISIN={}", savedBond.getId(), savedBond.getIsinCode());
        return savedBond;
    }
    
    @Override
    @Transactional(readOnly = true)
    public boolean validateBond(Bond bond) {
        // 1. 필수 필드 검증
        if (bond.getIsinCode() == null || bond.getIsinCode().trim().isEmpty()) {
            log.warn("ISIN 코드가 없습니다");
            return false;
        }
        
        if (bond.getIssuer() == null || bond.getIssuer().trim().isEmpty()) {
            log.warn("발행자 정보가 없습니다");
            return false;
        }
        
        if (bond.getIssueDate() == null || bond.getMaturityDate() == null) {
            log.warn("발행일 또는 만기일이 없습니다");
            return false;
        }
        
        // 2. ISIN 코드 형식 검증 (한국: KR로 시작하는 12자리)
        if (!isValidKoreanIsinCode(bond.getIsinCode())) {
            log.warn("유효하지 않은 한국 ISIN 코드 형식: {}", bond.getIsinCode());
            return false;
        }
        
        // 3. 만기일 검증 (발행일보다 늦어야 함)
        if (!bond.getMaturityDate().isAfter(bond.getIssueDate())) {
            log.warn("만기일이 발행일보다 빠릅니다: 발행일={}, 만기일={}", 
                    bond.getIssueDate(), bond.getMaturityDate());
            return false;
        }
        
        // 4. 쿠폰율 검증 (0% 이상 20% 이하로 제한)
        if (bond.getCouponRate() == null || 
            bond.getCouponRate().compareTo(BigDecimal.ZERO) < 0 ||
            bond.getCouponRate().compareTo(new BigDecimal("0.20")) > 0) {
            log.warn("유효하지 않은 쿠폰율: {}", bond.getCouponRate());
            return false;
        }
        
        // 5. 만기일 검증 (과거 날짜 허용하지 않음)
        if (bond.getMaturityDate().isBefore(LocalDate.now())) {
            log.warn("만기일이 과거입니다: {}", bond.getMaturityDate());
            return false;
        }
        
        return true;
    }
    
    @Override
    @Transactional(readOnly = true)
    public boolean isDuplicateIsinCode(String isinCode) {
        return bondRepository.existsByIsinCode(isinCode);
    }
    
    @Override
    public int processBondMaturity(LocalDate maturityDate) {
        log.info("채권 만기 처리 시작: 만기일={}", maturityDate);
        
        List<Bond> maturityBonds = bondRepository.findBondsMaturityToday(maturityDate);
        
        int processedCount = 0;
        for (Bond bond : maturityBonds) {
            try {
                bond.mature();
                bondRepository.save(bond);
                processedCount++;
                
                log.info("채권 만기 처리 완료: ISIN={}, ID={}", bond.getIsinCode(), bond.getId());
                
            } catch (Exception e) {
                log.error("채권 만기 처리 실패: ISIN={}, 오류={}", bond.getIsinCode(), e.getMessage(), e);
            }
        }
        
        log.info("채권 만기 처리 완료: 처리건수={}/{}", processedCount, maturityBonds.size());
        return processedCount;
    }
    
    @Override
    @Transactional(readOnly = true)
    public BigDecimal calculateInterest(Long bondId, BigDecimal principalAmount, int holdingDays) {
        Bond bond = bondRepository.findById(bondId)
            .orElseThrow(() -> new InvalidTransactionException("채권을 찾을 수 없습니다: " + bondId));
        
        if (holdingDays <= 0) {
            return BigDecimal.ZERO;
        }
        
        return bond.calculateDailyInterest(principalAmount, holdingDays);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Bond> filterInvestmentGradeBonds(List<Bond> bonds) {
        return bonds.stream()
                .filter(Bond::isInvestmentGrade)
                .collect(Collectors.toList());
    }
    
    @Override
    public Bond updateCreditRating(Long bondId, String newRating) {
        log.info("채권 신용등급 업데이트 시작: ID={}, 새등급={}", bondId, newRating);
        
        Bond bond = bondRepository.findById(bondId)
            .orElseThrow(() -> new InvalidTransactionException("채권을 찾을 수 없습니다: " + bondId));
        
        // 신용등급 유효성 검증
        if (!isValidCreditRating(newRating)) {
            throw new InvalidTransactionException("유효하지 않은 신용등급: " + newRating);
        }
        
        String oldRating = bond.getCreditRating();
        bond.setCreditRating(newRating);
        
        Bond savedBond = bondRepository.save(bond);
        
        log.info("채권 신용등급 업데이트 완료: ISIN={}, 기존등급={}, 새등급={}", 
                bond.getIsinCode(), oldRating, newRating);
        
        return savedBond;
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Bond> findBondsNearingMaturity(int daysThreshold) {
        LocalDate cutoffDate = LocalDate.now().plusDays(daysThreshold);
        return bondRepository.findBondsNearMaturity(LocalDate.now(), 
                org.springframework.data.domain.Pageable.unpaged()).getContent();
    }
    
    // =============================
    // Private Helper Methods
    // =============================
    
    /**
     * 한국 ISIN 코드 형식 검증
     * @param isinCode ISIN 코드
     * @return 유효성
     */
    private boolean isValidKoreanIsinCode(String isinCode) {
        if (isinCode == null || isinCode.length() != 12) {
            return false;
        }
        
        // KR로 시작해야 함
        if (!isinCode.startsWith("KR")) {
            return false;
        }
        
        // 나머지는 숫자여야 함
        String numericPart = isinCode.substring(2);
        return numericPart.matches("\\d{10}");
    }
    
    /**
     * 신용등급 유효성 검증
     * @param rating 신용등급
     * @return 유효성
     */
    private boolean isValidCreditRating(String rating) {
        if (rating == null || rating.trim().isEmpty()) {
            return false;
        }
        
        // 한국 주요 신용평가사 등급 기준
        String[] validRatings = {
            "AAA", "AA+", "AA", "AA-", "A+", "A", "A-",
            "BBB+", "BBB", "BBB-", "BB+", "BB", "BB-",
            "B+", "B", "B-", "CCC+", "CCC", "CCC-",
            "CC", "C", "D"
        };
        
        for (String validRating : validRatings) {
            if (validRating.equals(rating)) {
                return true;
            }
        }
        
        return false;
    }
}
