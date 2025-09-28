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

/**
 * 채권 관리 REST Controller
 * 순수하게 HTTP 요청/응답 처리만 담당하는 Adapter
 * 모든 비즈니스 로직은 Application Layer (UseCase)에서 처리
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
            @Valid @RequestBody BondCreateDto request) {
        
        log.info("채권 등록 API 호출: ISIN={}", request.isinCode());
        
        BondResponseDto response = bondManagementUseCase.registerBond(request);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * 채권 상세 조회
     */
    @GetMapping("/{bondId}")
    @Operation(summary = "채권 상세 조회")
    public ResponseEntity<BondResponseDto> getBond(
            @Parameter(description = "채권 ID") @PathVariable Long bondId) {
        
        log.info("채권 상세 조회 API 호출: bondId={}", bondId);
        
        return ResponseEntity.ok(bondManagementUseCase.getBondById(bondId));
    }
    
    /**
     * ISIN 코드로 채권 조회
     */
    @GetMapping("/isin/{isinCode}")
    @Operation(summary = "ISIN 코드로 채권 조회")
    public ResponseEntity<BondResponseDto> getBondByIsin(
            @Parameter(description = "ISIN 코드") @PathVariable String isinCode) {
        
        log.info("ISIN 코드로 채권 조회 API 호출: isinCode={}", isinCode);
        
        return ResponseEntity.ok(bondManagementUseCase.getBondByIsinCode(isinCode));
    }
    
    /**
     * 채권 검색
     */
    @PostMapping("/search")
    @Operation(summary = "채권 검색", description = "복합 조건으로 채권을 검색합니다")
    public ResponseEntity<Page<BondResponseDto>> searchBonds(
            @RequestBody BondSearchDto searchDto,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("채권 검색 API 호출");
        
        return ResponseEntity.ok(bondManagementUseCase.searchBonds(searchDto, pageable));
    }
    
    /**
     * 발행자별 채권 조회
     */
    @GetMapping("/issuer/{issuer}")
    @Operation(summary = "발행자별 채권 조회")
    public ResponseEntity<Page<BondResponseDto>> getBondsByIssuer(
            @Parameter(description = "발행자") @PathVariable String issuer,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("발행자별 채권 조회 API 호출: issuer={}", issuer);
        
        return ResponseEntity.ok(bondManagementUseCase.getBondsByIssuer(issuer, pageable));
    }
    
    /**
     * 투자등급 채권 조회
     */
    @GetMapping("/investment-grade")
    @Operation(summary = "투자등급 채권 조회")
    public ResponseEntity<Page<BondResponseDto>> getInvestmentGradeBonds(
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("투자등급 채권 조회 API 호출");
        
        return ResponseEntity.ok(bondManagementUseCase.getInvestmentGradeBonds(pageable));
    }
    
    /**
     * 만기 임박 채권 조회
     */
    @GetMapping("/near-maturity")
    @Operation(summary = "만기 임박 채권 조회")
    public ResponseEntity<Page<BondResponseDto>> getBondsNearMaturity(
            @Parameter(description = "임계 일수") @RequestParam(defaultValue = "30") int days,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("만기 임박 채권 조회 API 호출: days={}", days);
        
        return ResponseEntity.ok(bondManagementUseCase.getBondsNearMaturity(days, pageable));
    }
    
    /**
     * 채권 신용등급 업데이트
     */
    @PutMapping("/{bondId}/credit-rating")
    @Operation(summary = "채권 신용등급 업데이트")
    public ResponseEntity<BondResponseDto> updateCreditRating(
            @Parameter(description = "채권 ID") @PathVariable Long bondId,
            @Parameter(description = "새 신용등급") @RequestParam String newRating) {
        
        log.info("채권 신용등급 업데이트 API 호출: bondId={}, newRating={}", bondId, newRating);
        
        return ResponseEntity.ok(bondManagementUseCase.updateCreditRating(bondId, newRating));
    }
    
    /**
     * 채권 이자 계산
     */
    @GetMapping("/{bondId}/interest")
    @Operation(summary = "채권 이자 계산")
    public ResponseEntity<BigDecimal> calculateInterest(
            @Parameter(description = "채권 ID") @PathVariable Long bondId,
            @Parameter(description = "원금") @RequestParam BigDecimal principalAmount,
            @Parameter(description = "보유일수") @RequestParam int holdingDays) {
        
        log.info("채권 이자 계산 API 호출: bondId={}, principalAmount={}, holdingDays={}", 
                bondId, principalAmount, holdingDays);
        
        return ResponseEntity.ok(
                bondManagementUseCase.calculateBondInterest(bondId, principalAmount, holdingDays)
        );
    }
    
    /**
     * 채권 만기 배치 처리
     */
    @PostMapping("/batch/maturity")
    @Operation(summary = "채권 만기 배치 처리")
    public ResponseEntity<Integer> processBondMaturity(
            @Parameter(description = "만기일") @RequestParam LocalDate maturityDate) {
        
        log.info("채권 만기 배치 처리 API 호출: maturityDate={}", maturityDate);
        
        return ResponseEntity.ok(bondManagementUseCase.processBondMaturity(maturityDate));
    }
}
