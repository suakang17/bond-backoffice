package com.bank.bondbackoffice.domain.service.impl;

import com.bank.bondbackoffice.domain.entity.Portfolio;
import com.bank.bondbackoffice.domain.entity.Transaction;
import com.bank.bondbackoffice.domain.exception.InsufficientBalanceException;
import com.bank.bondbackoffice.domain.exception.InvalidTransactionException;
import com.bank.bondbackoffice.domain.repository.PortfolioRepository;
import com.bank.bondbackoffice.domain.repository.TransactionRepository;
import com.bank.bondbackoffice.domain.service.TradingDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * 거래 도메인 서비스 구현체
 * 
 * 금융권 거래 특성상 ACID 특성을 엄격히 보장해야 함:
 * - Atomicity: 거래는 All-or-Nothing (매입/매도, 포트폴리오 업데이트 동시 성공)
 * - Consistency: 거래 전후 포트폴리오 잔고 일관성 유지
 * - Isolation: 동시 거래 간 격리 보장 (READ_COMMITTED + 낙관적 락)
 * - Durability: 확정된 거래는 영구 보존
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TradingDomainServiceImpl implements TradingDomainService {
    
    private final TransactionRepository transactionRepository;
    private final PortfolioRepository portfolioRepository;
    private final TransactionTemplate transactionTemplate;
    
    /**
     * 매입 주문 처리
     * 
     * 트랜잭션 정책:
     * - REQUIRES_NEW: 각 거래는 독립된 트랜잭션 (다른 거래 실패가 영향 안함)
     * - READ_COMMITTED: 커밋된 데이터만 읽어 Dirty Read 방지
     * - 타임아웃 15초: 채권 거래는 빠른 처리 필요
     * - 낙관적 락: 동시 거래 시 포트폴리오 충돌 감지
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED,
        timeout = 15,
        rollbackFor = Exception.class
    )
    @Retryable(
        retryFor = OptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public Transaction executeBuyOrder(Portfolio portfolio, Integer quantity, 
                                     BigDecimal unitPrice, Transaction.TradingPlatform platform,
                                     String counterparty) {
        
        log.info("매입 주문 처리 시작: 포트폴리오={}, 수량={}, 단가={}", 
                portfolio.getId(), quantity, unitPrice);
        
        // 1. 거래 전 검증
        validateBuyOrder(portfolio, quantity, unitPrice);
        
        // 2. 거래 엔티티 생성
        Transaction transaction = createBuyTransaction(portfolio, quantity, unitPrice, platform, counterparty);
        
        // 3. 포트폴리오 업데이트 (낙관적 락 활용)
        updatePortfolioForBuy(portfolio, quantity);
        
        // 4. 거래 저장
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        log.info("매입 주문 처리 완료: 거래ID={}", savedTransaction.getId());
        return savedTransaction;
    }
    
    /**
     * 매도 주문 처리
     * 
     * 매도는 매입보다 더 엄격한 검증 필요:
     * - 보유 수량 부족 체크
     * - 거래정지 종목 체크
     * - 매도 제한 체크
     */
    @Override
    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        isolation = Isolation.READ_COMMITTED, 
        timeout = 15,
        rollbackFor = Exception.class
    )
    @Retryable(
        retryFor = OptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 100)
    )
    public Transaction executeSellOrder(Portfolio portfolio, Integer quantity,
                                      BigDecimal unitPrice, Transaction.TradingPlatform platform,
                                      String counterparty) {
        
        log.info("매도 주문 처리 시작: 포트폴리오={}, 수량={}, 단가={}", 
                portfolio.getId(), quantity, unitPrice);
        
        // 1. 거래 전 검증 (매도는 더 엄격)
        validateSellOrder(portfolio, quantity, unitPrice);
        
        // 2. 보유 수량 충분성 검증 (실시간)
        if (!canSell(portfolio.getId(), quantity)) {
            throw new InsufficientBalanceException(
                String.format("보유 수량 부족: 요청=%d, 보유=%d", quantity, portfolio.getQuantity())
            );
        }
        
        // 3. 거래 엔티티 생성
        Transaction transaction = createSellTransaction(portfolio, quantity, unitPrice, platform, counterparty);
        
        // 4. 포트폴리오 업데이트 (낙관적 락)
        updatePortfolioForSell(portfolio, quantity);
        
        // 5. 거래 저장
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        log.info("매도 주문 처리 완료: 거래ID={}", savedTransaction.getId());
        return savedTransaction;
    }
    
    /**
     * 거래 확인 처리
     * 거래소/상대방 확인 후 거래 상태를 CONFIRMED로 변경
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, timeout = 10)
    public Transaction confirmTransaction(Long transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new InvalidTransactionException("거래를 찾을 수 없습니다: " + transactionId));
        
        if (transaction.getStatus() != Transaction.TransactionStatus.PENDING) {
            throw new InvalidTransactionException("확인 가능한 상태가 아닙니다: " + transaction.getStatus());
        }
        
        transaction.confirm();
        return transactionRepository.save(transaction);
    }
    
    /**
     * 거래 취소 처리
     * 취소 시 포트폴리오 원복 필요 (보상 트랜잭션)
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, timeout = 10) 
    public Transaction cancelTransaction(Long transactionId, String reason) {
        return transactionTemplate.execute(status -> {
            try {
                Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new InvalidTransactionException("거래를 찾을 수 없습니다: " + transactionId));
                
                if (transaction.getStatus() != Transaction.TransactionStatus.PENDING) {
                    throw new InvalidTransactionException("취소 가능한 상태가 아닙니다: " + transaction.getStatus());
                }
                
                // 포트폴리오 원복 (보상 트랜잭션)
                revertPortfolioChanges(transaction);
                
                // 거래 취소
                transaction.cancel(reason);
                
                return transactionRepository.save(transaction);
                
            } catch (Exception e) {
                log.error("거래 취소 실패: transactionId={}, reason={}", transactionId, e.getMessage());
                status.setRollbackOnly();
                throw e;
            }
        });
    }
    
    // =============================
    // Private Helper Methods
    // =============================
    
    private void validateBuyOrder(Portfolio portfolio, Integer quantity, BigDecimal unitPrice) {
        if (portfolio.getBond().getStatus() != com.bank.bondbackoffice.domain.entity.Bond.BondStatus.ACTIVE) {
            throw new InvalidTransactionException("거래 불가능한 채권입니다: " + portfolio.getBond().getStatus());
        }
        
        if (quantity <= 0 || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException("수량과 단가는 0보다 커야 합니다");
        }
    }
    
    private void validateSellOrder(Portfolio portfolio, Integer quantity, BigDecimal unitPrice) {
        validateBuyOrder(portfolio, quantity, unitPrice);
        
        // 추가 매도 검증
        if (portfolio.getQuantity() < quantity) {
            throw new InsufficientBalanceException("보유 수량이 부족합니다");
        }
    }
    
    private Transaction createBuyTransaction(Portfolio portfolio, Integer quantity, BigDecimal unitPrice,
                                           Transaction.TradingPlatform platform, String counterparty) {
        return Transaction.builder()
            .transactionReference(generateTransactionReference())
            .portfolio(portfolio)
            .transactionType(Transaction.TransactionType.BUY)
            .quantity(quantity)
            .unitPrice(unitPrice)
            .transactionAmount(unitPrice.multiply(BigDecimal.valueOf(quantity)))
            .status(Transaction.TransactionStatus.PENDING)
            .tradingPlatform(platform)
            .counterparty(counterparty)
            .tradeDate(LocalDate.now())
            .settlementDate(LocalDate.now().plusDays(1)) // T+1 정산
            .build();
    }
    
    private Transaction createSellTransaction(Portfolio portfolio, Integer quantity, BigDecimal unitPrice,
                                            Transaction.TradingPlatform platform, String counterparty) {
        return Transaction.builder()
            .transactionReference(generateTransactionReference())
            .portfolio(portfolio)
            .transactionType(Transaction.TransactionType.SELL)
            .quantity(quantity)
            .unitPrice(unitPrice)
            .transactionAmount(unitPrice.multiply(BigDecimal.valueOf(quantity)))
            .status(Transaction.TransactionStatus.PENDING)
            .tradingPlatform(platform)
            .counterparty(counterparty)
            .tradeDate(LocalDate.now())
            .settlementDate(LocalDate.now().plusDays(1)) // T+1 정산
            .build();
    }
    
    private void updatePortfolioForBuy(Portfolio portfolio, Integer quantity) {
        portfolio.addQuantity(quantity);
        portfolioRepository.save(portfolio);
    }
    
    private void updatePortfolioForSell(Portfolio portfolio, Integer quantity) {
        portfolio.subtractQuantity(quantity);
        portfolioRepository.save(portfolio);
    }
    
    private void revertPortfolioChanges(Transaction transaction) {
        Portfolio portfolio = transaction.getPortfolio();
        
        if (transaction.getTransactionType() == Transaction.TransactionType.BUY) {
            // 매입 취소 → 수량 차감
            portfolio.subtractQuantity(transaction.getQuantity());
        } else {
            // 매도 취소 → 수량 증가
            portfolio.addQuantity(transaction.getQuantity());
        }
        
        portfolioRepository.save(portfolio);
    }
    
    private String generateTransactionReference() {
        return "TXN-" + System.currentTimeMillis() + "-" + 
               UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
    
    @Override
    public String generateTransactionReference(LocalDate tradeDate) {
        // 거래일 기반 참조번호 생성 (YYYYMMDD-일련번호 형식)
        String dateStr = tradeDate.toString().replace("-", "");
        String sequence = String.format("%06d", System.currentTimeMillis() % 1000000);
        return "REF-" + dateStr + "-" + sequence;
    }
    
    @Override
    public boolean canSell(Long portfolioId, Integer requestQuantity) {
        Portfolio portfolio = portfolioRepository.findById(portfolioId)
            .orElseThrow(() -> new InvalidTransactionException("포트폴리오를 찾을 수 없습니다: " + portfolioId));
        
        return portfolio.getQuantity() >= requestQuantity;
    }
    
    @Override
    public boolean isWithinTradingLimit(String customerId, BigDecimal transactionAmount) {
        // 고객별 일일 거래한도 검증
        BigDecimal dailyLimit = getDailyTradingLimit(customerId, LocalDate.now());
        
        // 당일 거래 누적 금액 조회 (임시로 0 반환 - 실제로는 DB에서 조회)
        // TODO: TransactionRepository에 getTodayTransactionTotal 메서드 추가 필요
        BigDecimal todayTotal = BigDecimal.ZERO; // transactionRepository.getTodayTransactionTotal(customerId, LocalDate.now()).orElse(BigDecimal.ZERO);
        
        BigDecimal newTotal = todayTotal.add(transactionAmount);
        return newTotal.compareTo(dailyLimit) <= 0;
    }
    
    @Override
    public BigDecimal getDailyTradingLimit(String customerId, LocalDate tradeDate) {
        // 실제로는 고객별 한도 테이블에서 조회
        return new BigDecimal("1000000000"); // 10억원 기본 한도
    }
    
    @Override
    public boolean reportToKofia(Long transactionId) {
        // KOFIA 보고 로직 (외부 API 호출)
        log.info("KOFIA 보고 처리: transactionId={}", transactionId);
        return true;
    }
    
    @Override
    public int processUnreportedTransactions() {
        // 미보고 거래 배치 처리
        return 0;
    }
}
