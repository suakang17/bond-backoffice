package com.bank.bondbackoffice.domain.service.impl;

import com.bank.bondbackoffice.application.dto.BondSearchDto;
import com.bank.bondbackoffice.domain.entity.Bond;
import com.bank.bondbackoffice.domain.exception.BondBackofficeException;
import com.bank.bondbackoffice.domain.repository.BondRepository;
import com.bank.bondbackoffice.domain.service.BondDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 채권 도메인 서비스 구현체
 * 순수한 비즈니스 로직만 처리하는 Domain Layer
 * 복잡한 비즈니스 규칙, 도메인 정책, 계산 로직을 담당
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BondDomainServiceImpl implements BondDomainService {
    
    private final BondRepository bondRepository;
    
    @Override
    public Bond registerBond(Bond bond) {
        log.info("채권 등록 도메인 로직 처리: ISIN={}", bond.getIsinCode());
        
        // 1. 비즈니스 규칙 검증
        validateBondForRegistration(bond);
        
        // 2. ISIN 코드 중복 확인 (도메인 정책)
        if (bondRepository.existsByIsinCode(bond.getIsinCode())) {
            throw new BondBackofficeException("이미 등록된 ISIN 코드입니다: " + bond.getIsinCode());
        }
        
        // 3. 채권 상태 초기화 (도메인 정책)
        bond.activate();
        
        // 4. 채권 등록
        Bond savedBond = bondRepository.save(bond);
        
        log.info("채권 등록 완료: ID={}, ISIN={}", savedBond.getId(), savedBond.getIsinCode());
        return savedBond;
    }
    
    @Override
    public Bond updateCreditRating(Long bondId, String newRating) {
        Bond bond = bondRepository.findById(bondId)
                .orElseThrow(() -> new BondBackofficeException("채권을 찾을 수 없습니다: " + bondId));
        
        // 신용등급 유효성 검증 (Domain Service 책임)
        validateCreditRating(newRating);
        
        // 도메인 엔티티의 비즈니스 로직 활용 (상태 변경은 Entity가 담당)
        bond.changeCreditRating(newRating);
        
        return bondRepository.save(bond);
    }
    
    @Override
    public Page<Bond> searchBonds(BondSearchDto searchDto, Pageable pageable) {
        // 복잡한 검색 로직 처리 (실제로는 QueryDSL 사용)
        if (searchDto.issuer() != null && searchDto.bondType() != null) {
            return bondRepository.findByIssuerAndBondType(
                    searchDto.issuer(), 
                    Bond.BondType.valueOf(searchDto.bondType()), 
                    pageable
            );
        } else if (searchDto.issuer() != null) {
            return bondRepository.findByIssuerContainingIgnoreCase(searchDto.issuer(), pageable);
        } else if (searchDto.bondType() != null) {
            return bondRepository.findByBondType(Bond.BondType.valueOf(searchDto.bondType()), pageable);
        } else {
            return bondRepository.findAll(pageable);
        }
    }
    
    @Override
    public Page<Bond> getInvestmentGradeBonds(Pageable pageable) {
        // 도메인 정책: 투자등급 채권 필터링
        return bondRepository.findInvestmentGradeBonds(pageable);
    }
    
    @Override
    public Page<Bond> getBondsNearMaturity(int days, Pageable pageable) {
        LocalDate thresholdDate = LocalDate.now().plusDays(days);
        
        // 도메인 정책: 만기 임박 채권 = 현재일로부터 N일 이내 만기 + 활성 상태
        return bondRepository.findByMaturityDateBetweenAndStatus(
                LocalDate.now(), 
                thresholdDate, 
                Bond.BondStatus.ACTIVE, 
                pageable
        );
    }
    
    @Override
    public java.util.List<Bond> findBondsNearingMaturity(int daysThreshold) {
        LocalDate thresholdDate = LocalDate.now().plusDays(daysThreshold);
        
        log.info("만기 임박 채권 조회: 임계일수={}, 기준일={}", daysThreshold, thresholdDate);
        
        // 도메인 정책: 현재일로부터 지정된 일수 이내에 만기되는 활성 채권들
        Page<Bond> bondsPage = bondRepository.findByMaturityDateBetweenAndStatus(
                LocalDate.now(), 
                thresholdDate, 
                Bond.BondStatus.ACTIVE,
                org.springframework.data.domain.Pageable.unpaged()
        );
        
        return bondsPage.getContent();
    }
    
    @Override
    public List<Bond> filterInvestmentGradeBonds(List<Bond> bonds) {
        // 투자등급 채권만 필터링 (AAA ~ BBB-)
        return bonds.stream()
                .filter(Bond::isInvestmentGrade)
                .collect(java.util.stream.Collectors.toList());
    }
    
    @Override
    public boolean validateBond(Bond bond) {
        try {
            validateBondForRegistration(bond);
            return true;
        } catch (BondBackofficeException e) {
            log.warn("채권 검증 실패: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public boolean isDuplicateIsinCode(String isinCode) {
        return bondRepository.existsByIsinCode(isinCode);
    }
    
    @Override
    public BigDecimal calculateInterest(Long bondId, BigDecimal principalAmount, int holdingDays) {
        Bond bond = bondRepository.findById(bondId)
                .orElseThrow(() -> new BondBackofficeException("채권을 찾을 수 없습니다: " + bondId));
        
        // 비즈니스 규칙 검증
        if (principalAmount == null || principalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondBackofficeException("원금은 0보다 커야 합니다");
        }
        
        if (holdingDays < 0) {
            throw new BondBackofficeException("보유일수는 0 이상이어야 합니다");
        }
        
        // 도메인 엔티티의 비즈니스 로직 활용
        return bond.calculateDailyInterest(principalAmount, holdingDays);
    }
    
    @Override
    public int processBondMaturity(LocalDate maturityDate) {
        log.info("채권 만기 배치 처리 시작: maturityDate={}", maturityDate);
        
        // 도메인 정책: 특정 날짜에 만기되는 활성 채권들을 만기 처리
        var bondsToProcess = bondRepository.findByMaturityDateAndStatus(
                maturityDate, 
                Bond.BondStatus.ACTIVE
        );
        
        int processedCount = 0;
        for (Bond bond : bondsToProcess) {
            try {
                // 도메인 엔티티의 상태 변경 메서드 활용
                bond.mature();
                bondRepository.save(bond);
                processedCount++;
                
                log.debug("채권 만기 처리 완료: ISIN={}", bond.getIsinCode());
                
            } catch (Exception e) {
                log.error("채권 만기 처리 실패: ISIN={}, 오류={}", bond.getIsinCode(), e.getMessage());
            }
        }
        
        log.info("채권 만기 배치 처리 완료: 처리건수={}", processedCount);
        return processedCount;
    }
    
    // =============================
    // Private Business Logic Methods
    // 순수한 도메인 규칙과 정책들
    // =============================
    
    /**
     * 채권 등록 시 비즈니스 규칙 검증
     */
    private void validateBondForRegistration(Bond bond) {
        // 비즈니스 규칙 1: 발행일은 미래일 수 없음
        if (bond.getIssueDate().isAfter(LocalDate.now())) {
            throw new BondBackofficeException("발행일은 미래일 수 없습니다");
        }
        
        // 비즈니스 규칙 2: 만기일은 발행일보다 늦어야 함 (이미 검증 어노테이션에서 처리)
        if (!bond.getMaturityDate().isAfter(bond.getIssueDate())) {
            throw new BondBackofficeException("만기일은 발행일보다 늦어야 합니다");
        }
        
        // 비즈니스 규칙 3: 만기일은 최소 30일 이상이어야 함
        if (bond.getIssueDate().until(bond.getMaturityDate()).getDays() < 30) {
            throw new BondBackofficeException("채권의 만기는 최소 30일 이상이어야 합니다");
        }
        
        // 비즈니스 규칙 4: 쿠폰율 범위 검증 (0% ~ 20%)
        if (bond.getCouponRate().compareTo(BigDecimal.valueOf(0.2)) > 0) {
            throw new BondBackofficeException("쿠폰율은 20%를 초과할 수 없습니다");
        }
        
        // 비즈니스 규칙 5: 정부채의 경우 신용등급 제한
        if (bond.isGovernmentBond() && bond.getCreditRating() != null 
            && !"AAA".equals(bond.getCreditRating())) {
            throw new BondBackofficeException("정부채의 신용등급은 AAA만 가능합니다");
        }
    }
    
    /**
     * 신용등급 유효성 검증 (한국 신용평가 기준)
     */
    private void validateCreditRating(String rating) {
        if (rating == null) {
            return; // null 허용
        }
        
        String[] validRatings = {
                "AAA", "AA+", "AA", "AA-", "A+", "A", "A-",
                "BBB+", "BBB", "BBB-", "BB+", "BB", "BB-",
                "B+", "B", "B-", "CCC+", "CCC", "CCC-", "CC", "C", "D"
        };
        
        boolean isValid = false;
        for (String validRating : validRatings) {
            if (validRating.equals(rating)) {
                isValid = true;
                break;
            }
        }
        
        if (!isValid) {
            throw new BondBackofficeException("유효하지 않은 신용등급입니다: " + rating);
        }
    }
}
