package com.bank.bondbackoffice.application.usecase.impl;

import com.bank.bondbackoffice.application.dto.*;
import com.bank.bondbackoffice.application.usecase.BondManagementUseCase;
import com.bank.bondbackoffice.domain.entity.Bond;
import com.bank.bondbackoffice.domain.repository.BondRepository;
import com.bank.bondbackoffice.domain.service.BondDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 채권 관리 Use Case 구현체
 * DTO ↔ Domain Entity 변환과 비즈니스 흐름 조정을 담당
 * 순수한 비즈니스 로직은 Domain Service에서 처리
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BondManagementUseCaseImpl implements BondManagementUseCase {
    
    private final BondDomainService bondDomainService;
    private final BondRepository bondRepository;
    
    @Override
    public BondResponseDto registerBond(BondCreateDto createDto) {
        log.info("채권 등록 요청: ISIN={}, 발행자={}", createDto.isinCode(), createDto.issuer());
        
        // 1. DTO to Domain Entity 변환 (Application Layer 책임)
        Bond bond = convertToDomainEntity(createDto);
        
        // 2. 도메인 서비스를 통한 비즈니스 로직 처리
        Bond savedBond = bondDomainService.registerBond(bond);
        
        // 3. Domain Entity to Response DTO 변환 (Application Layer 책임)
        return convertToResponseDto(savedBond);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BondResponseDto getBondById(Long bondId) {
        Bond bond = bondRepository.findById(bondId)
                .orElseThrow(() -> new IllegalArgumentException("채권을 찾을 수 없습니다: " + bondId));
        
        return convertToResponseDto(bond);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BondResponseDto getBondByIsinCode(String isinCode) {
        Bond bond = bondRepository.findByIsinCode(isinCode)
                .orElseThrow(() -> new IllegalArgumentException("채권을 찾을 수 없습니다: " + isinCode));
        
        return convertToResponseDto(bond);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> searchBonds(BondSearchDto searchDto, Pageable pageable) {
        // 검색 조건을 도메인 서비스에 위임
        Page<Bond> bonds = bondDomainService.searchBonds(searchDto, pageable);
        return bonds.map(this::convertToResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> getBondsByIssuer(String issuer, Pageable pageable) {
        Page<Bond> bonds = bondRepository.findByIssuerContainingIgnoreCase(issuer, pageable);
        return bonds.map(this::convertToResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> getInvestmentGradeBonds(Pageable pageable) {
        // 투자등급 판별 로직은 Domain에서 처리
        Page<Bond> bonds = bondDomainService.getInvestmentGradeBonds(pageable);
        return bonds.map(this::convertToResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> getBondsNearMaturity(int days, Pageable pageable) {
        // 만기 임박 로직은 Domain에서 처리
        Page<Bond> bonds = bondDomainService.getBondsNearMaturity(days, pageable);
        return bonds.map(this::convertToResponseDto);
    }
    
    @Override
    public BondResponseDto updateCreditRating(Long bondId, String newRating) {
        Bond updatedBond = bondDomainService.updateCreditRating(bondId, newRating);
        return convertToResponseDto(updatedBond);
    }
    
    @Override
    public int processBondMaturity(LocalDate maturityDate) {
        return bondDomainService.processBondMaturity(maturityDate);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BigDecimal calculateBondInterest(Long bondId, BigDecimal principalAmount, int holdingDays) {
        return bondDomainService.calculateInterest(bondId, principalAmount, holdingDays);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Object[]> getBondDistributionByIssuer() {
        return bondRepository.countByIssuer();
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Object[]> getBondDistributionByType() {
        return bondRepository.countByBondType();
    }
    
    @Override
    @Transactional(readOnly = true)
    public BigDecimal getAverageCouponRate(String bondType) {
        return bondRepository.findAverageCouponRateByType(Bond.BondType.valueOf(bondType));
    }
    
    // =============================
    // Private Conversion Methods
    // Application Layer에서만 처리하는 DTO ↔ Entity 변환
    // =============================
    
    /**
     * BondCreateDto → Bond Entity 변환
     * 비즈니스 규칙: isListed가 null이면 기본값 false 적용
     */
    private Bond convertToDomainEntity(BondCreateDto dto) {
        return Bond.builder()
                .isinCode(dto.isinCode())
                .issuer(dto.issuer())
                .bondName(dto.bondName())
                .issueDate(dto.issueDate())
                .maturityDate(dto.maturityDate())
                .couponRate(dto.couponRate())
                .bondType(Bond.BondType.valueOf(dto.bondType()))
                .creditRating(dto.creditRating())
                .isListed(dto.isListed() != null ? dto.isListed() : false) // Application Layer에서 기본값 처리
                .build();
    }
    
    /**
     * Bond Entity → BondResponseDto 변환
     * 도메인 메서드를 활용하여 계산된 값들을 포함
     */
    private BondResponseDto convertToResponseDto(Bond bond) {
        return new BondResponseDto(
                bond.getId(),
                bond.getIsinCode(),
                bond.getIssuer(),
                bond.getBondName(),
                bond.getIssueDate(),
                bond.getMaturityDate(),
                bond.getCouponRate(),
                bond.getFaceValue(),
                bond.getBondType().name(),
                bond.getBondType().getDescription(),
                bond.getCreditRating(),
                bond.getIsListed(),
                bond.getStatus().name(),
                bond.getStatus().getDescription(),
                bond.getDaysToMaturity(),     // Domain 메서드 활용
                bond.isMatured(),             // Domain 메서드 활용
                bond.isInvestmentGrade(),     // Domain 메서드 활용
                bond.getCreatedAt(),
                bond.getUpdatedAt()
        );
    }
}
