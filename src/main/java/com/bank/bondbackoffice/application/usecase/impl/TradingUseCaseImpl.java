package com.bank.bondbackoffice.application.usecase.impl;

import com.bank.bondbackoffice.application.dto.*;
import com.bank.bondbackoffice.application.usecase.TradingUseCase;
import com.bank.bondbackoffice.domain.entity.Portfolio;
import com.bank.bondbackoffice.domain.entity.Transaction;
import com.bank.bondbackoffice.domain.repository.PortfolioRepository;
import com.bank.bondbackoffice.domain.repository.TransactionRepository;
import com.bank.bondbackoffice.domain.service.TradingDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 거래 관리 Use Case 구현체
 * 카카오뱅크 채권 백오피스의 거래 관리 업무 흐름 구현
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class TradingUseCaseImpl implements TradingUseCase {
    
    private final TradingDomainService tradingDomainService;
    private final TransactionRepository transactionRepository;
    private final PortfolioRepository portfolioRepository;
    
    @Override
    public TransactionResponseDto executeBuyOrder(BuyOrderDto buyOrderDto) {
        log.info("매입 주문 처리: portfolioId={}, quantity={}", 
                buyOrderDto.getPortfolioId(), buyOrderDto.getQuantity());
        
        Portfolio portfolio = portfolioRepository.findById(buyOrderDto.getPortfolioId())
                .orElseThrow(() -> new IllegalArgumentException("포트폴리오를 찾을 수 없습니다"));
        
        Transaction transaction = tradingDomainService.executeBuyOrder(
                portfolio,
                buyOrderDto.getQuantity(),
                buyOrderDto.getUnitPrice(),
                Transaction.TradingPlatform.valueOf(buyOrderDto.getTradingPlatform()),
                buyOrderDto.getCounterparty()
        );
        
        return convertToTransactionResponseDto(transaction);
    }
    
    @Override
    public TransactionResponseDto executeSellOrder(SellOrderDto sellOrderDto) {
        log.info("매도 주문 처리: portfolioId={}, quantity={}", 
                sellOrderDto.getPortfolioId(), sellOrderDto.getQuantity());
        
        Portfolio portfolio = portfolioRepository.findById(sellOrderDto.getPortfolioId())
                .orElseThrow(() -> new IllegalArgumentException("포트폴리오를 찾을 수 없습니다"));
        
        Transaction transaction = tradingDomainService.executeSellOrder(
                portfolio,
                sellOrderDto.getQuantity(),
                sellOrderDto.getUnitPrice(),
                Transaction.TradingPlatform.valueOf(sellOrderDto.getTradingPlatform()),
                sellOrderDto.getCounterparty()
        );
        
        return convertToTransactionResponseDto(transaction);
    }
    
    @Override
    public TransactionResponseDto confirmTransaction(Long transactionId) {
        Transaction transaction = tradingDomainService.confirmTransaction(transactionId);
        return convertToTransactionResponseDto(transaction);
    }
    
    @Override
    public TransactionResponseDto cancelTransaction(Long transactionId, String reason) {
        Transaction transaction = tradingDomainService.cancelTransaction(transactionId, reason);
        return convertToTransactionResponseDto(transaction);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponseDto> getTransactionsByCustomer(String customerId, Pageable pageable) {
        Page<Transaction> transactions = transactionRepository.findByCustomerId(customerId, pageable);
        return transactions.map(this::convertToTransactionResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponseDto> getTransactionsByAccount(String accountNumber, Pageable pageable) {
        Page<Transaction> transactions = transactionRepository.findByAccountNumber(accountNumber, pageable);
        return transactions.map(this::convertToTransactionResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponseDto> getTransactionsByDateRange(LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Page<Transaction> transactions = transactionRepository.findByTradeDateBetween(startDate, endDate, pageable);
        return transactions.map(this::convertToTransactionResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public TransactionResponseDto getTransactionById(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("거래를 찾을 수 없습니다: " + transactionId));
        return convertToTransactionResponseDto(transaction);
    }
    
    @Override
    @Transactional(readOnly = true)
    public TransactionResponseDto getTransactionByReference(String transactionReference) {
        Transaction transaction = transactionRepository.findByTransactionReference(transactionReference)
                .orElseThrow(() -> new IllegalArgumentException("거래를 찾을 수 없습니다: " + transactionReference));
        return convertToTransactionResponseDto(transaction);
    }
    
    @Override
    @Transactional(readOnly = true)
    public boolean checkSellAvailability(Long portfolioId, Integer requestQuantity) {
        return tradingDomainService.canSell(portfolioId, requestQuantity);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BigDecimal getDailyTradingLimit(String customerId, LocalDate tradeDate) {
        return tradingDomainService.getDailyTradingLimit(customerId, tradeDate);
    }
    
    @Override
    @Transactional(readOnly = true)
    public TradingStatsDto getDailyTradingStats(String customerId, LocalDate tradeDate) {
        Object[] stats = transactionRepository.getDailyTradingStatsByCustomer(customerId, tradeDate);
        
        return TradingStatsDto.builder()
                .customerId(customerId)
                .tradeDate(tradeDate)
                .buyAmount((BigDecimal) stats[0])
                .sellAmount((BigDecimal) stats[1])
                .totalCount((Integer) stats[2])
                .remainingDailyLimit(getDailyTradingLimit(customerId, tradeDate))
                .build();
    }
    
    @Override
    public boolean reportTransactionToKofia(Long transactionId) {
        return tradingDomainService.reportToKofia(transactionId);
    }
    
    @Override
    public int processUnreportedTransactions() {
        return tradingDomainService.processUnreportedTransactions();
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponseDto> getLargeTransactions(BigDecimal minAmount, LocalDate tradeDate, Pageable pageable) {
        // 실제로는 Repository에서 구현
        Page<Transaction> transactions = transactionRepository.findByTradeDateBetween(tradeDate, tradeDate, pageable);
        return transactions.map(this::convertToTransactionResponseDto);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<Object[]> getTradingStatsByPlatform(LocalDate tradeDate, Pageable pageable) {
        // 실제로는 Repository에서 구현
        return Page.empty();
    }
    
    // =============================
    // Private Helper Methods
    // =============================
    
    /**
     * Transaction Entity를 TransactionResponseDto로 변환
     */
    private TransactionResponseDto convertToTransactionResponseDto(Transaction transaction) {
        return TransactionResponseDto.builder()
                .id(transaction.getId())
                .transactionReference(transaction.getTransactionReference())
                .portfolioId(transaction.getPortfolio().getId())
                .customerId(transaction.getPortfolio().getCustomerId())
                .accountNumber(transaction.getPortfolio().getAccountNumber())
                .bond(convertToBondSummaryDto(transaction.getPortfolio().getBond()))
                .transactionType(transaction.getTransactionType().name())
                .transactionTypeDescription(transaction.getTransactionType().getDescription())
                .quantity(transaction.getQuantity())
                .unitPrice(transaction.getUnitPrice())
                .transactionAmount(transaction.getTransactionAmount())
                .commission(transaction.getCommission())
                .netAmount(transaction.getNetAmount())
                .executionTime(transaction.getExecutionTime())
                .tradeDate(transaction.getTradeDate())
                .settlementDate(transaction.getSettlementDate())
                .status(transaction.getStatus().name())
                .statusDescription(transaction.getStatus().getDescription())
                .tradingPlatform(transaction.getTradingPlatform() != null ? 
                        transaction.getTradingPlatform().name() : null)
                .counterparty(transaction.getCounterparty())
                .kofiaReported(transaction.getKofiaReported())
                .kofiaReportedAt(transaction.getKofiaReportedAt())
                .memo(transaction.getMemo())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
    
    /**
     * Bond Entity를 BondSummaryDto로 변환
     */
    private BondSummaryDto convertToBondSummaryDto(com.bank.bondbackoffice.domain.entity.Bond bond) {
        return BondSummaryDto.builder()
                .id(bond.getId())
                .isinCode(bond.getIsinCode())
                .issuer(bond.getIssuer())
                .bondName(bond.getBondName())
                .maturityDate(bond.getMaturityDate())
                .couponRate(bond.getCouponRate())
                .bondType(bond.getBondType().name())
                .bondTypeDescription(bond.getBondType().getDescription())
                .creditRating(bond.getCreditRating())
                .isListed(bond.getIsListed())
                .status(bond.getStatus().name())
                .build();
    }
}
