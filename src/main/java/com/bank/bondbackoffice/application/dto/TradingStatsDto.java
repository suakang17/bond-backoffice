package com.bank.bondbackoffice.application.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 거래 통계 DTO
 * 일일/월별 거래 통계 정보
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TradingStatsDto {
    
    private String customerId;
    private LocalDate tradeDate;
    private BigDecimal buyAmount;
    private BigDecimal sellAmount;
    private Integer buyCount;
    private Integer sellCount;
    private Integer totalCount;
    private BigDecimal totalAmount;
    private BigDecimal averageAmount;
    private BigDecimal remainingDailyLimit;
    
    /**
     * 순매수금액 (매입 - 매도)
     */
    public BigDecimal getNetBuyAmount() {
        BigDecimal buy = buyAmount != null ? buyAmount : BigDecimal.ZERO;
        BigDecimal sell = sellAmount != null ? sellAmount : BigDecimal.ZERO;
        return buy.subtract(sell);
    }
    
    /**
     * 매입비중 (%)
     */
    public BigDecimal getBuyRatio() {
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal buy = buyAmount != null ? buyAmount : BigDecimal.ZERO;
        return buy.divide(totalAmount, 4, java.math.RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }
}
