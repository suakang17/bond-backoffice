package com.bank.bondbackoffice.application.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 채권 생성 요청 DTO
 * 새로운 채권 등록 시 사용되는 데이터 전송 객체
 */
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BondCreateDto {
    
    @NotBlank(message = "ISIN 코드는 필수입니다")
    @Pattern(regexp = "^KR\\d{10}$", message = "유효하지 않은 한국 ISIN 코드 형식입니다")
    private String isinCode;
    
    @NotBlank(message = "발행자는 필수입니다")
    @Size(min = 2, max = 100, message = "발행자는 2-100자 사이여야 합니다")
    private String issuer;
    
    @NotBlank(message = "채권명은 필수입니다")
    @Size(min = 5, max = 200, message = "채권명은 5-200자 사이여야 합니다")
    private String bondName;
    
    @NotNull(message = "발행일자는 필수입니다")
    @PastOrPresent(message = "발행일자는 현재 또는 과거 날짜여야 합니다")
    private LocalDate issueDate;
    
    @NotNull(message = "만기일자는 필수입니다")
    @Future(message = "만기일자는 미래 날짜여야 합니다")
    private LocalDate maturityDate;
    
    @NotNull(message = "쿠폰율은 필수입니다")
    @DecimalMin(value = "0.0", message = "쿠폰율은 0% 이상이어야 합니다")
    @DecimalMax(value = "0.20", message = "쿠폰율은 20% 이하여야 합니다")
    @Digits(integer = 1, fraction = 4, message = "쿠폰율은 소수점 4자리까지 입력 가능합니다")
    private BigDecimal couponRate;
    
    @DecimalMin(value = "1000.00", message = "액면가는 최소 1,000원 이상이어야 합니다")
    @DecimalMax(value = "1000000.00", message = "액면가는 최대 1,000,000원 이하여야 합니다")
    private BigDecimal faceValue;
    
    @NotBlank(message = "채권 종류는 필수입니다")
    @Pattern(regexp = "^(GOVERNMENT|CORPORATE|MUNICIPAL|FINANCIAL)$", 
             message = "유효하지 않은 채권 종류입니다")
    private String bondType;
    
    @Pattern(regexp = "^(AAA|AA\\+|AA|AA-|A\\+|A|A-|BBB\\+|BBB|BBB-|BB\\+|BB|BB-|B\\+|B|B-|CCC\\+|CCC|CCC-|CC|C|D)$",
             message = "유효하지 않은 신용등급입니다")
    private String creditRating;
    
    private Boolean isListed = false;
    
    @Size(max = 500, message = "비고는 500자 이하여야 합니다")
    private String remarks;
    
    @AssertTrue(message = "만기일은 발행일보다 늦어야 합니다")
    public boolean isMaturityAfterIssue() {
        if (issueDate == null || maturityDate == null) {
            return true;
        }
        return maturityDate.isAfter(issueDate);
    }
}
