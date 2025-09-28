package com.bank.bondbackoffice.infrastructure.config.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 트랜잭션 모니터링 Aspect
 * 금융권 특성상 모든 트랜잭션 상태를 로깅하여 추적 가능하도록 함
 */
@Aspect
@Component
@Slf4j
public class TransactionAspect {
    
    /**
     * Trading 관련 메서드의 트랜잭션 상태 모니터링
     * 특히 매매 거래는 ACID 특성 보장이 중요
     */
    @Around("execution(* com.bank.bondbackoffice.application.usecase.*Trading*.*(..))")
    public Object monitorTradingTransaction(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();
        
        log.info("=== 거래 트랜잭션 시작: {}.{} ===", className, methodName);
        log.info("트랜잭션 활성: {}", TransactionSynchronizationManager.isActualTransactionActive());
        log.info("읽기 전용: {}", TransactionSynchronizationManager.isCurrentTransactionReadOnly());
        log.info("트랜잭션 이름: {}", TransactionSynchronizationManager.getCurrentTransactionName());
        
        long startTime = System.currentTimeMillis();
        
        try {
            Object result = joinPoint.proceed();
            
            long endTime = System.currentTimeMillis();
            log.info("=== 거래 트랜잭션 성공: {}.{} ({}ms) ===", 
                    className, methodName, endTime - startTime);
            
            return result;
            
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            log.error("=== 거래 트랜잭션 실패: {}.{} ({}ms) - {} ===", 
                    className, methodName, endTime - startTime, e.getMessage());
            throw e;
        }
    }
    
    /**
     * Settlement 관련 메서드의 트랜잭션 모니터링
     * DVP 정산은 원자성이 절대적으로 중요
     */
    @Around("execution(* com.bank.bondbackoffice.domain.service.*Settlement*.*(..))")
    public Object monitorSettlementTransaction(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        
        log.info("=== DVP 정산 트랜잭션 시작: {} ===", methodName);
        
        // 정산은 반드시 트랜잭션 내에서 실행되어야 함
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            log.error("정산 프로세스가 트랜잭션 외부에서 실행됨 - 중단");
            throw new IllegalStateException("정산 프로세스는 반드시 트랜잭션 내에서 실행되어야 합니다");
        }
        
        return joinPoint.proceed();
    }
}
