package com.bank.bondbackoffice.infrastructure.adapter.controller;

import com.bank.bondbackoffice.application.dto.*;
import com.bank.bondbackoffice.application.usecase.TradingUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 거래 관리 REST Controller
 * 카카오뱅크 채권 백오피스의 채권 거래 API
 */
@RestController
@RequestMapping("/api/v1/trading")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Trading Management", description = "채권 거래 관리 API")
public class TradingController {
    
    private final TradingUseCase tradingUseCase;
    
    /**
     * 채권 매입 주문
     */
    @PostMapping("/buy")
    @Operation(summary = "채권 매입", description = "채권 매입 주문을 실행합니다")
    public ResponseEntity<TransactionResponseDto> executeBuyOrder(
            @Valid @RequestBody BuyOrderDto buyOrderDto) {
        
        log.info("채권 매입 주문 API 호출: portfolioId={}, quantity={}", 
                buyOrderDto.getPortfolioId(), buyOrderDto.getQuantity());
        
        TransactionResponseDto response = tradingUseCase.executeBuyOrder(buyOrderDto);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * 채권 매도 주문
     */
    @PostMapping("/sell")
    @Operation(summary = "채권 매도", description = "채권 매도 주문을 실행합니다")
    public ResponseEntity<TransactionResponseDto> executeSellOrder(
            @Valid @RequestBody SellOrderDto sellOrderDto) {
        
        log.info("채권 매도 주문 API 호출: portfolioId={}, quantity={}", 
                sellOrderDto.getPortfolioId(), sellOrderDto.getQuantity());
        
        TransactionResponseDto response = tradingUseCase.executeSellOrder(sellOrderDto);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * 거래 확인
     */
    @PostMapping("/transactions/{transactionId}/confirm")
    @Operation(summary = "거래 확인", description = "대기 중인 거래를 확인 처리합니다")
    public ResponseEntity<TransactionResponseDto> confirmTransaction(
            @Parameter(description = "거래 ID") @PathVariable Long transactionId) {
        
        log.info("거래 확인 API 호출: transactionId={}", transactionId);
        
        TransactionResponseDto response = tradingUseCase.confirmTransaction(transactionId);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 거래 취소
     */
    @PostMapping("/transactions/{transactionId}/cancel")
    @Operation(summary = "거래 취소", description = "거래를 취소 처리합니다")
    public ResponseEntity<TransactionResponseDto> cancelTransaction(
            @Parameter(description = "거래 ID") @PathVariable Long transactionId,
            @Parameter(description = "취소 사유") @RequestParam String reason) {
        
        log.info("거래 취소 API 호출: transactionId={}, reason={}", transactionId, reason);
        
        TransactionResponseDto response = tradingUseCase.cancelTransaction(transactionId, reason);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 거래 상세 조회
     */
    @GetMapping("/transactions/{transactionId}")
    @Operation(summary = "거래 상세 조회", description = "거래 ID로 상세 정보를 조회합니다")
    public ResponseEntity<TransactionResponseDto> getTransactionById(
            @Parameter(description = "거래 ID") @PathVariable Long transactionId) {
        
        log.info("거래 상세 조회 API 호출: transactionId={}", transactionId);
        
        TransactionResponseDto response = tradingUseCase.getTransactionById(transactionId);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 고객별 거래 내역 조회
     */
    @GetMapping("/transactions/customer/{customerId}")
    @Operation(summary = "고객별 거래 내역", description = "특정 고객의 거래 내역을 조회합니다")
    public ResponseEntity<Page<TransactionResponseDto>> getTransactionsByCustomer(
            @Parameter(description = "고객 ID") @PathVariable String customerId,
            @PageableDefault(size = 20) Pageable pageable) {
        
        log.info("고객별 거래 내역 조회 API 호출: customerId={}", customerId);
        
        Page<TransactionResponseDto> response = tradingUseCase.getTransactionsByCustomer(customerId, pageable);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 일일 거래 한도 확인
     */
    @GetMapping("/daily-limit/{customerId}")
    @Operation(summary = "일일 거래 한도 확인", description = "고객의 일일 거래 한도를 확인합니다")
    public ResponseEntity<BigDecimal> getDailyTradingLimit(
            @Parameter(description = "고객 ID") @PathVariable String customerId,
            @Parameter(description = "거래일") @RequestParam(required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        
        if (tradeDate == null) {
            tradeDate = LocalDate.now();
        }
        
        log.info("일일 거래 한도 확인 API 호출: customerId={}, tradeDate={}", customerId, tradeDate);
        
        BigDecimal limit = tradingUseCase.getDailyTradingLimit(customerId, tradeDate);
        
        return ResponseEntity.ok(limit);
    }
    
    /**
     * KOFIA 미보고 거래 일괄 처리
     */
    @PostMapping("/batch/kofia-report")
    @Operation(summary = "KOFIA 미보고 거래 일괄 처리", description = "미보고된 거래들을 KOFIA에 일괄 보고합니다")
    public ResponseEntity<Integer> processUnreportedTransactions() {
        
        log.info("KOFIA 미보고 거래 일괄 처리 API 호출");
        
        Integer processedCount = tradingUseCase.processUnreportedTransactions();
        
        return ResponseEntity.ok(processedCount);
    }
}
