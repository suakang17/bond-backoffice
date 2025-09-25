package com.bank.bondbackoffice.application.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 거래 응답 DTO
 * 거래 정보 조회 시 반환되는 데이터 전송 객체
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponseDto {
    
    private Long id;
    private String transactionReference;
    private Long portfolioId;
    private String customerId;
    private String accountNumber;
    private BondSummaryDto bond;
    private String transactionType;
    private String transactionTypeDescription;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal transactionAmount;
    private BigDecimal commission;
    private BigDecimal netAmount;
    private LocalDateTime executionTime;
    private LocalDate tradeDate;
    private LocalDate settlementDate;
    private String status;
    private String statusDescription;
    private String tradingPlatform;
    private String counterparty;
    private Boolean kofiaReported;
    private LocalDateTime kofiaReportedAt;
    private String memo;
    private LocalDateTime createdAt;
    
    /**
     * 매입 거래 여부
     */
    public Boolean isPurchaseTransaction() {
        return "BUY".equals(transactionType) || "REDEMPTION".equals(transactionType);
    }
    
    /**
     * 대액거래 여부 (10억원 이상)
     */
    public Boolean isLargeTransaction() {
        if (transactionAmount == null) {
            return false;
        }
        return transactionAmount.compareTo(new BigDecimal("1000000000")) >= 0;
    }
}
