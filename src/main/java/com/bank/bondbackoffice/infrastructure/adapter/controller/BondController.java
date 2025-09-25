package com.bank.bondbackoffice.infrastructure.adapter.controller;

import com.bank.bondbackoffice.application.dto.*;
import com.bank.bondbackoffice.application.usecase.BondManagementUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 채권 관리 REST Controller
 * 카카오뱅크 채권 백오피스의 채권 관리 API
 */
@RestController
@RequestMapping("/api/v1/bonds")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Bond Management", description = "채권 관리 API")
public class BondController {
    
    private final BondManagementUseCase bondManagementUseCase;
    
    /**
     * 새 채권 등록
     */
    @PostMapping
    @Operation(summary = "채권 등록", description = "새로운 채권을 시스템에 등록합니다")
    public ResponseEntity<BondResponseDto> registerBond(
            @Valid @RequestBody BondCreateDto createDto) {
        
        log.info("채권 등록 API 호출: ISIN={}", createDto.getIsinCode());
        
        BondResponseDto response = bondManagementUseCase.registerBond(createDto);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * 채권 상세 조회
     */
    @GetMapping("/{bondId}")
    @Operation(summary = "채권 상세 조회", description = "채권 ID로 상세 정보를 조회합니다")
    public ResponseEntity<BondResponseDto> getBondById(
            @Parameter(description = "채권 ID") @PathVariable Long bondId) {
        
        log.info("채권 상세 조회 API 호출: bondId={}", bondId);
        
        BondResponseDto response = bondManagementUseCase.getBondById(bondId);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * ISIN 코드로 채권 조회
     */
    @GetMapping("/isin/{isinCode}")
    @Operation(summary = "ISIN 코드로 채권 조회", description = "ISIN 코드로 채권 정보를 조회합니다")
    public ResponseEntity<BondResponseDto> getBondByIsinCode(
            @Parameter(description = "ISIN 코드") @PathVariable String isinCode) {
        
        log.info("ISIN 코드로 채권 조회 API 호출: isinCode={}", isinCode);
        
        BondResponseDto response = bondManagementUseCase.getBondByIsinCode(isinCode);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 채권 검색 (복합 조건)
     */
    @PostMapping("/search")
    @Operation(summary = "채권 검색", description = "복합 조건으로 채권을 검색합니다")
    public ResponseEntity<Page<BondResponseDto>> searchBonds(
            @RequestBody BondSearchDto searchDto,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("채권 검색 API 호출: searchDto={}", searchDto);
        
        Page<BondResponseDto> response = bondManagementUseCase.searchBonds(searchDto, pageable);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 발행자별 채권 조회
     */
    @GetMapping("/issuer/{issuer}")
    @Operation(summary = "발행자별 채권 조회", description = "특정 발행자의 채권 목록을 조회합니다")
    public ResponseEntity<Page<BondResponseDto>> getBondsByIssuer(
            @Parameter(description = "발행자") @PathVariable String issuer,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("발행자별 채권 조회 API 호출: issuer={}", issuer);
        
        Page<BondResponseDto> response = bondManagementUseCase.getBondsByIssuer(issuer, pageable);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 투자등급 채권 조회
     */
    @GetMapping("/investment-grade")
    @Operation(summary = "투자등급 채권 조회", description = "투자등급(BBB- 이상) 채권 목록을 조회합니다")
    public ResponseEntity<Page<BondResponseDto>> getInvestmentGradeBonds(
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("투자등급 채권 조회 API 호출");
        
        Page<BondResponseDto> response = bondManagementUseCase.getInvestmentGradeBonds(pageable);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 만기 임박 채권 조회
     */
    @GetMapping("/near-maturity")
    @Operation(summary = "만기 임박 채권 조회", description = "만기가 임박한 채권 목록을 조회합니다")
    public ResponseEntity<Page<BondResponseDto>> getBondsNearMaturity(
            @Parameter(description = "임계 일수") @RequestParam(defaultValue = "30") int days,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("만기 임박 채권 조회 API 호출: days={}", days);
        
        Page<BondResponseDto> response = bondManagementUseCase.getBondsNearMaturity(days, pageable);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 채권 신용등급 업데이트
     */
    @PutMapping("/{bondId}/credit-rating")
    @Operation(summary = "채권 신용등급 업데이트", description = "채권의 신용등급을 업데이트합니다")
    public ResponseEntity<BondResponseDto> updateCreditRating(
            @Parameter(description = "채권 ID") @PathVariable Long bondId,
            @Parameter(description = "새 신용등급") @RequestParam String newRating) {
        
        log.info("채권 신용등급 업데이트 API 호출: bondId={}, newRating={}", bondId, newRating);
        
        BondResponseDto response = bondManagementUseCase.updateCreditRating(bondId, newRating);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 채권 이자 계산
     */
    @GetMapping("/{bondId}/interest")
    @Operation(summary = "채권 이자 계산", description = "특정 채권의 이자를 계산합니다")
    public ResponseEntity<BigDecimal> calculateBondInterest(
            @Parameter(description = "채권 ID") @PathVariable Long bondId,
            @Parameter(description = "원금") @RequestParam BigDecimal principalAmount,
            @Parameter(description = "보유일수") @RequestParam int holdingDays) {
        
        log.info("채권 이자 계산 API 호출: bondId={}, principalAmount={}, holdingDays={}", 
                bondId, principalAmount, holdingDays);
        
        BigDecimal interest = bondManagementUseCase.calculateBondInterest(bondId, principalAmount, holdingDays);
        
        return ResponseEntity.ok(interest);
    }
    
    /**
     * 채권 만기 배치 처리
     */
    @PostMapping("/batch/maturity")
    @Operation(summary = "채권 만기 배치 처리", description = "특정 날짜에 만기되는 채권들을 일괄 처리합니다")
    public ResponseEntity<Integer> processBondMaturity(
            @Parameter(description = "만기일") @RequestParam LocalDate maturityDate) {
        
        log.info("채권 만기 배치 처리 API 호출: maturityDate={}", maturityDate);
        
        int processedCount = bondManagementUseCase.processBondMaturity(maturityDate);
        
        return ResponseEntity.ok(processedCount);
    }
    
    /**
     * 발행자별 채권 분포 통계
     */
    @GetMapping("/stats/distribution/issuer")
    @Operation(summary = "발행자별 채권 분포", description = "발행자별 채권 수 분포를 조회합니다")
    public ResponseEntity<List<Object[]>> getBondDistributionByIssuer() {
        
        log.info("발행자별 채권 분포 통계 API 호출");
        
        List<Object[]> distribution = bondManagementUseCase.getBondDistributionByIssuer();
        
        return ResponseEntity.ok(distribution);
    }
    
    /**
     * 채권 종류별 분포 통계
     */
    @GetMapping("/stats/distribution/type")
    @Operation(summary = "채권 종류별 분포", description = "채권 종류별 분포를 조회합니다")
    public ResponseEntity<List<Object[]>> getBondDistributionByType() {
        
        log.info("채권 종류별 분포 통계 API 호출");
        
        List<Object[]> distribution = bondManagementUseCase.getBondDistributionByType();
        
        return ResponseEntity.ok(distribution);
    }
    
    /**
     * 채권 종류별 평균 쿠폰율
     */
    @GetMapping("/stats/average-coupon-rate")
    @Operation(summary = "평균 쿠폰율", description = "특정 채권 종류의 평균 쿠폰율을 조회합니다")
    public ResponseEntity<BigDecimal> getAverageCouponRate(
            @Parameter(description = "채권 종류") @RequestParam String bondType) {
        
        log.info("평균 쿠폰율 조회 API 호출: bondType={}", bondType);
        
        BigDecimal averageRate = bondManagementUseCase.getAverageCouponRate(bondType);
        
        return ResponseEntity.ok(averageRate);
    }
}
