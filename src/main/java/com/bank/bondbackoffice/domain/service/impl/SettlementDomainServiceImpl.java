package com.bank.bondbackoffice.domain.service.impl;

import com.bank.bondbackoffice.domain.entity.Settlement;
import com.bank.bondbackoffice.domain.entity.Transaction;
import com.bank.bondbackoffice.domain.exception.SettlementProcessingException;
import com.bank.bondbackoffice.domain.repository.SettlementRepository;
import com.bank.bondbackoffice.domain.service.SettlementDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 정산 도메인 서비스 구현체
 * 카카오뱅크 채권 백오피스의 DVP 정산 관련 비즈니스 로직 구현
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class SettlementDomainServiceImpl implements SettlementDomainService {
    
    private final SettlementRepository settlementRepository;
    private final AtomicInteger ksdSequence = new AtomicInteger(1);
    
    @Override
    public Settlement createSettlement(Transaction transaction) {
        log.info("정산 생성: 거래ID={}", transaction.getId());
        
        Settlement settlement = Settlement.builder()
                .transaction(transaction)
                .settlementDate(transaction.getSettlementDate())
                .settlementAmount(transaction.getNetAmount())
                .netSettlementAmount(transaction.getNetAmount())
                .build();
        
        return settlementRepository.save(settlement);
    }
    
    @Override
    public Settlement startDvpProcessing(Long settlementId) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementProcessingException("정산을 찾을 수 없습니다"));
        
        settlement.startProcessing();
        return settlementRepository.save(settlement);
    }
    
    @Override
    public Settlement completeDelivery(Long settlementId, String ksdReference) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementProcessingException("정산을 찾을 수 없습니다"));
        
        settlement.completeDelivery(ksdReference);
        return settlementRepository.save(settlement);
    }
    
    @Override
    public Settlement completePayment(Long settlementId, String bokWireReference) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementProcessingException("정산을 찾을 수 없습니다"));
        
        settlement.completePayment(bokWireReference);
        return settlementRepository.save(settlement);
    }
    
    @Override
    public Settlement failSettlement(Long settlementId, String failureReason) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementProcessingException("정산을 찾을 수 없습니다"));
        
        settlement.fail(failureReason);
        return settlementRepository.save(settlement);
    }
    
    @Override
    public boolean retrySettlement(Long settlementId) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new SettlementProcessingException("정산을 찾을 수 없습니다"));
        
        if (settlement.retry()) {
            settlementRepository.save(settlement);
            return true;
        }
        return false;
    }
    
    @Override
    public int processBatchSettlement(LocalDate settlementDate) {
        List<Settlement> pendingSettlements = settlementRepository.findPendingSettlementsForProcessing(settlementDate);
        
        int processedCount = 0;
        for (Settlement settlement : pendingSettlements) {
            try {
                startDvpProcessing(settlement.getId());
                processedCount++;
            } catch (Exception e) {
                log.error("정산 처리 실패: ID={}", settlement.getId(), e);
            }
        }
        return processedCount;
    }
    
    @Override
    public int retryFailedSettlements() {
        List<Settlement> failedSettlements = settlementRepository.findFailedSettlementsForRetry();
        
        int retryCount = 0;
        for (Settlement settlement : failedSettlements) {
            if (retrySettlement(settlement.getId())) {
                retryCount++;
            }
        }
        return retryCount;
    }
    
    @Override
    public String generateKsdReference(LocalDate settlementDate) {
        int sequence = ksdSequence.getAndIncrement();
        return Settlement.generateKsdReference(settlementDate, sequence);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Settlement> findDelayedSettlements(int cutoffHours) {
        LocalDateTime cutoffTime = LocalDateTime.now().minusHours(cutoffHours);
        return settlementRepository.findDelayedSettlements(cutoffTime);
    }
    
    @Override
    @Transactional(readOnly = true)
    public double calculateSettlementCompletionRate(LocalDate settlementDate) {
        Object[] stats = settlementRepository.getDailySettlementStats(settlementDate);
        
        Long totalCount = (Long) stats[0];
        Long completedCount = (Long) stats[1];
        
        if (totalCount == null || totalCount == 0) {
            return 0.0;
        }
        
        return (completedCount.doubleValue() / totalCount.doubleValue()) * 100.0;
    }
}
