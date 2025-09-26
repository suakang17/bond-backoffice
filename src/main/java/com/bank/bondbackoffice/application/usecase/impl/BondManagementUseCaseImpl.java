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
 * 카카오뱅크 채권 백오피스의 채권 관리 업무 흐름 구현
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
        log.info("채권 등록 요청: ISIN={}, 발행자={}", createDto.getIsinCode(), createDto.getIssuer());
        
        // DTO to Entity 변환
        Bond bond = Bond.builder()
                .isinCode(createDto.getIsinCode())
                .issuer(createDto.getIssuer())
                .bondName(createDto.getBondName())
                .issueDate(createDto.getIssueDate())
                .maturityDate(createDto.getMaturityDate())
                .couponRate(createDto.getCouponRate())
                .faceValue(createDto.getFaceValue())
                .bondType(Bond.BondType.valueOf(createDto.getBondType()))
                .creditRating(createDto.getCreditRating())
                .isListed(createDto.getIsListed())
                .build();
        
        // 도메인 서비스를 통한 등록
        Bond savedBond = bondDomainService.registerBond(bond);
        
        // Entity to DTO 변환
        return convertToBondResponseDto(savedBond);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BondResponseDto getBondById(Long bondId) {
        Bond bond = bondRepository.findById(bondId)
                .orElseThrow(() -> new IllegalArgumentException("채권을 찾을 수 없습니다: " + bondId));
        
        return convertToBondResponseDto(bond);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BondResponseDto getBondByIsinCode(String isinCode) {
        Bond bond = bondRepository.findByIsinCode(isinCode)
                .orElseThrow(() -> new IllegalArgumentException("채권을 찾을 수 없습니다: " + isinCode));
        
        return convertToBondResponseDto(bond);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> searchBonds(BondSearchDto searchDto, Pageable pageable) {
        // 간단한 검색 조건만 구현 (실제로는 QueryDSL 사용)
        Page<Bond> bonds;
        
        if (searchDto.getIssuer() != null) {
            bonds = bondRepository.findByIssuerContainingIgnoreCase(searchDto.getIssuer(), pageable);
        } else {
            bonds = bondRepository.findAll(pageable);
        }
        
        return bonds.map(this::convertToBondResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> getBondsByIssuer(String issuer, Pageable pageable) {
        Page<Bond> bonds = bondRepository.findByIssuerContainingIgnoreCase(issuer, pageable);
        return bonds.map(this::convertToBondResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> getInvestmentGradeBonds(Pageable pageable) {
        Page<Bond> bonds = bondRepository.findInvestmentGradeBonds(pageable);
        return bonds.map(this::convertToBondResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<BondResponseDto> getBondsNearMaturity(int days, Pageable pageable) {
        Page<Bond> bonds = bondRepository.findBondsNearMaturity(LocalDate.now(), pageable);
        return bonds.map(this::convertToBondResponseDto);
    }
    
    @Override
    public BondResponseDto updateCreditRating(Long bondId, String newRating) {
        Bond updatedBond = bondDomainService.updateCreditRating(bondId, newRating);
        return convertToBondResponseDto(updatedBond);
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
    // Private Helper Methods
    // =============================
    
    /**
     * Bond Entity를 BondResponseDto로 변환
     */
    private BondResponseDto convertToBondResponseDto(Bond bond) {
        return BondResponseDto.builder()
                .id(bond.getId())
                .isinCode(bond.getIsinCode())
                .issuer(bond.getIssuer())
                .bondName(bond.getBondName())
                .issueDate(bond.getIssueDate())
                .maturityDate(bond.getMaturityDate())
                .couponRate(bond.getCouponRate())
                .couponRatePercent(bond.getCouponRate().multiply(BigDecimal.valueOf(100))
                        .setScale(2, java.math.RoundingMode.HALF_UP) + "%")
                .faceValue(bond.getFaceValue())
                .bondType(bond.getBondType().name())
                .bondTypeDescription(bond.getBondType().getDescription())
                .creditRating(bond.getCreditRating())
                .isListed(bond.getIsListed())
                .status(bond.getStatus().name())
                .statusDescription(bond.getStatus().getDescription())
                .daysToMaturity(bond.getDaysToMaturity())
                .isMatured(bond.isMatured())
                .isGovernmentBond(bond.isGovernmentBond())
                .isInvestmentGrade(bond.isInvestmentGrade())
                .createdAt(bond.getCreatedAt())
                .updatedAt(bond.getUpdatedAt())
                .build();
    }
}
