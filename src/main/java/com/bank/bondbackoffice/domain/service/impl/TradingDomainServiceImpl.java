package com.bank.bondbackoffice.domain.service.impl;

import com.bank.bondbackoffice.domain.entity.Transaction;
import com.bank.bondbackoffice.domain.entity.Portfolio;
import com.bank.bondbackoffice.domain.exception.InsufficientBalanceException;
import com.bank.bondbackoffice.domain.exception.InvalidTransactionException;
import com.bank.bondbackoffice.domain.repository.TransactionRepository;
import com.bank.bondbackoffice.domain.repository.PortfolioRepository;
import com.bank.bondbackoffice.domain.service.TradingDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 거래 도메인 서비스 구현체
 * 카카오뱅크 채권 백오피스의 거래 관련 비즈니스 로직 구현
 */
@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class TradingDomainServiceImpl implements TradingDomainService {
    
    private final TransactionRepository transactionRepository;
    private final PortfolioRepository portfolioRepository;
    
    // 거래 참조번호 생성용 시퀀스
    private final AtomicInteger dailySequence = new AtomicInteger(1);
    
    // 설정값 주입
    @Value("${bond.backoffice.kofia-report-timeout:15}")
    private int kofiaReportTimeoutMinutes;
    
    // 기본 거래 한도 (100억원)
    private static final BigDecimal DEFAULT_DAILY_LIMIT = new BigDecimal("10000000000");
    
    @Override
    public Transaction executeBuyOrder(Portfolio portfolio, Integer quantity, BigDecimal unitPrice, 
                                     Transaction.TradingPlatform platform, String counterparty) {
        
        log.info("매입 거래 실행 시작: 포트폴리오={}, 수량={}, 단가={}", 
                portfolio.getId(), quantity, unitPrice);
        
        // 1. 거래 유효성 검증
        validateTradeParameters(quantity, unitPrice);
        
        // 2. 거래금액 계산
        BigDecimal transactionAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));
        
        // 3. 거래 한도 확인
        if (!isWithinTradingLimit(portfolio.getCustomerId(), transactionAmount)) {
            throw new InvalidTransactionException("일일 거래 한도를 초과했습니다");
        }
        
        // 4. 거래 생성
        Transaction transaction = Transaction.builder()
                .transactionReference(generateTransactionReference(LocalDate.now()))
                .portfolio(portfolio)
                .transactionType(Transaction.TransactionType.BUY)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .transactionAmount(transactionAmount)
                .commission(calculateCommission(transactionAmount))
                .executionTime(LocalDateTime.now())
                .tradeDate(LocalDate.now())
                .status(Transaction.TransactionStatus.PENDING)
                .tradingPlatform(platform)
                .counterparty(counterparty)
                .build();
        
        // 5. 순거래금액 계산
        transaction.calculateNetAmount();
        
        // 6. 거래 저장
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        log.info("매입 거래 생성 완료: 거래ID={}, 참조번호={}", 
                savedTransaction.getId(), savedTransaction.getTransactionReference());
        
        return savedTransaction;
    }
    
    @Override
    public Transaction executeSellOrder(Portfolio portfolio, Integer quantity, BigDecimal unitPrice,
                                      Transaction.TradingPlatform platform, String counterparty) {
        
        log.info("매도 거래 실행 시작: 포트폴리오={}, 수량={}, 단가={}", 
                portfolio.getId(), quantity, unitPrice);
        
        // 1. 거래 유효성 검증
        validateTradeParameters(quantity, unitPrice);
        
        // 2. 매도 가능 수량 확인
        if (!canSell(portfolio.getId(), quantity)) {
            throw new InsufficientBalanceException(quantity, portfolio.getQuantity());
        }
        
        // 3. 거래금액 계산
        BigDecimal transactionAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));
        
        // 4. 거래 생성
        Transaction transaction = Transaction.builder()
                .transactionReference(generateTransactionReference(LocalDate.now()))
                .portfolio(portfolio)
                .transactionType(Transaction.TransactionType.SELL)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .transactionAmount(transactionAmount)
                .commission(calculateCommission(transactionAmount))
                .executionTime(LocalDateTime.now())
                .tradeDate(LocalDate.now())
                .status(Transaction.TransactionStatus.PENDING)
                .tradingPlatform(platform)
                .counterparty(counterparty)
                .build();
        
        // 5. 순거래금액 계산
        transaction.calculateNetAmount();
        
        // 6. 거래 저장
        Transaction savedTransaction = transactionRepository.save(transaction);
        
        log.info("매도 거래 생성 완료: 거래ID={}, 참조번호={}", 
                savedTransaction.getId(), savedTransaction.getTransactionReference());
        
        return savedTransaction;
    }
    
    @Override
    public Transaction confirmTransaction(Long transactionId) {
        log.info("거래 확인 처리 시작: 거래ID={}", transactionId);
        
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new InvalidTransactionException("거래를 찾을 수 없습니다: " + transactionId));
        
        // 거래 확인 처리
        transaction.confirm();
        
        // 포트폴리오 업데이트
        updatePortfolioPosition(transaction);
        
        Transaction confirmedTransaction = transactionRepository.save(transaction);
        
        // KOFIA 보고 (비동기 처리)
        reportToKofia(transactionId);
        
        log.info("거래 확인 완료: 거래ID={}, 정산일={}", 
                confirmedTransaction.getId(), confirmedTransaction.getSettlementDate());
        
        return confirmedTransaction;
    }
    
    @Override
    public Transaction cancelTransaction(Long transactionId, String reason) {
        log.info("거래 취소 처리 시작: 거래ID={}, 사유={}", transactionId, reason);
        
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new InvalidTransactionException("거래를 찾을 수 없습니다: " + transactionId));
        
        // 거래 취소 처리
        transaction.cancel(reason);
        
        Transaction cancelledTransaction = transactionRepository.save(transaction);
        
        log.info("거래 취소 완료: 거래ID={}", cancelledTransaction.getId());
        return cancelledTransaction;
    }
    
    @Override
    @Transactional(readOnly = true)
    public boolean canSell(Long portfolioId, Integer requestQuantity) {
        Portfolio portfolio = portfolioRepository.findById(portfolioId)
                .orElseThrow(() -> new InvalidTransactionException("포트폴리오를 찾을 수 없습니다: " + portfolioId));
        
        return portfolio.getQuantity() >= requestQuantity && requestQuantity > 0;
    }
    
    @Override
    @Transactional(readOnly = true)
    public boolean isWithinTradingLimit(String customerId, BigDecimal transactionAmount) {
        LocalDate today = LocalDate.now();
        
        // 오늘 거래 통계 조회
        Object[] todayStats = transactionRepository.getDailyTradingStatsByCustomer(customerId, today);
        
        BigDecimal todayBuyAmount = (BigDecimal) todayStats[0];
        BigDecimal todaySellAmount = (BigDecimal) todayStats[1];
        
        if (todayBuyAmount == null) todayBuyAmount = BigDecimal.ZERO;
        if (todaySellAmount == null) todaySellAmount = BigDecimal.ZERO;
        
        BigDecimal todayTotalAmount = todayBuyAmount.add(todaySellAmount);
        BigDecimal newTotalAmount = todayTotalAmount.add(transactionAmount);
        
        return newTotalAmount.compareTo(DEFAULT_DAILY_LIMIT) <= 0;
    }
    
    @Override
    public boolean reportToKofia(Long transactionId) {
        try {
            log.info("KOFIA 보고 처리 시작: 거래ID={}", transactionId);
            
            Transaction transaction = transactionRepository.findById(transactionId)
                    .orElseThrow(() -> new InvalidTransactionException("거래를 찾을 수 없습니다: " + transactionId));
            
            // KOFIA 보고 처리 (실제로는 외부 API 호출)
            simulateKofiaReporting(transaction);
            
            // 보고 완료 처리
            transaction.reportToKofia();
            transactionRepository.save(transaction);
            
            log.info("KOFIA 보고 완료: 거래ID={}, 보고시간={}", 
                    transactionId, transaction.getKofiaReportedAt());
            
            return true;
            
        } catch (Exception e) {
            log.error("KOFIA 보고 실패: 거래ID={}, 오류={}", transactionId, e.getMessage(), e);
            return false;
        }
    }
    
    @Override
    public int processUnreportedTransactions() {
        log.info("KOFIA 미보고 거래 일괄 처리 시작");
        
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(kofiaReportTimeoutMinutes);
        List<Transaction> unreportedTransactions = transactionRepository.findUnreportedTransactionsToKofia(deadline);
        
        int processedCount = 0;
        for (Transaction transaction : unreportedTransactions) {
            try {
                if (reportToKofia(transaction.getId())) {
                    processedCount++;
                }
            } catch (Exception e) {
                log.error("미보고 거래 처리 실패: 거래ID={}, 오류={}", 
                        transaction.getId(), e.getMessage());
            }
        }
        
        log.info("KOFIA 미보고 거래 일괄 처리 완료: 처리건수={}/{}", 
                processedCount, unreportedTransactions.size());
        
        return processedCount;
    }
    
    @Override
    public String generateTransactionReference(LocalDate tradeDate) {
        int sequence = dailySequence.getAndIncrement();
        return Transaction.generateTransactionReference(tradeDate, sequence);
    }
    
    @Override
    @Transactional(readOnly = true)
    public BigDecimal getDailyTradingLimit(String customerId, LocalDate tradeDate) {
        Object[] todayStats = transactionRepository.getDailyTradingStatsByCustomer(customerId, tradeDate);
        
        BigDecimal todayBuyAmount = (BigDecimal) todayStats[0];
        BigDecimal todaySellAmount = (BigDecimal) todayStats[1];
        
        if (todayBuyAmount == null) todayBuyAmount = BigDecimal.ZERO;
        if (todaySellAmount == null) todaySellAmount = BigDecimal.ZERO;
        
        BigDecimal todayTotalAmount = todayBuyAmount.add(todaySellAmount);
        
        return DEFAULT_DAILY_LIMIT.subtract(todayTotalAmount);
    }
    
    // =============================
    // Private Helper Methods
    // =============================
    
    /**
     * 거래 파라미터 유효성 검증
     */
    private void validateTradeParameters(Integer quantity, BigDecimal unitPrice) {
        if (quantity == null || quantity <= 0) {
            throw new InvalidTransactionException("유효하지 않은 거래 수량: " + quantity);
        }
        
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException("유효하지 않은 거래 단가: " + unitPrice);
        }
        
        // 최소 거래 단위 검증 (1구좌 단위)
        if (quantity < 1) {
            throw new InvalidTransactionException("최소 거래 수량은 1구좌입니다");
        }
        
        // 최대 거래 금액 검증 (100억원)
        BigDecimal transactionAmount = unitPrice.multiply(BigDecimal.valueOf(quantity));
        if (transactionAmount.compareTo(new BigDecimal("10000000000")) > 0) {
            throw new InvalidTransactionException("단일 거래 최대 금액(100억원)을 초과했습니다");
        }
    }
    
    /**
     * 수수료 계산
     * 실제로는 거래 플랫폼별, 거래 금액별로 차등 적용
     */
    private BigDecimal calculateCommission(BigDecimal transactionAmount) {
        // 기본 수수료율: 0.1%
        return transactionAmount.multiply(new BigDecimal("0.001"))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }
    
    /**
     * 포트폴리오 포지션 업데이트
     */
    private void updatePortfolioPosition(Transaction transaction) {
        Portfolio portfolio = transaction.getPortfolio();
        
        if (transaction.isPurchaseTransaction()) {
            // 매입: 포지션 증가
            portfolio.addPosition(transaction.getQuantity(), transaction.getUnitPrice());
        } else if (transaction.isSaleTransaction()) {
            // 매도: 포지션 감소
            portfolio.reducePosition(transaction.getQuantity());
        }
        
        portfolioRepository.save(portfolio);
        
        log.info("포트폴리오 업데이트 완료: 포트폴리오ID={}, 거래후수량={}", 
                portfolio.getId(), portfolio.getQuantity());
    }
    
    /**
     * KOFIA 보고 시뮬레이션
     * 실제로는 KOFIA API 호출
     */
    private void simulateKofiaReporting(Transaction transaction) {
        log.debug("KOFIA 보고 시뮬레이션: 거래참조번호={}", transaction.getTransactionReference());
        
        // 실제로는 여기서 HTTP 요청을 통해 KOFIA 시스템에 보고
        // 임의의 처리 시간 시뮬레이션
        try {
            Thread.sleep(100); // 100ms 대기
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
