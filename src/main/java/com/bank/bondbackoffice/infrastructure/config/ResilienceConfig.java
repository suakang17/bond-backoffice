package com.bank.bondbackoffice.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * 시스템 안정성 및 가용성 설정
 * - Circuit Breaker: 외부 서비스 장애 시 빠른 실패
 * - Retry: 일시적 장애에 대한 재시도
 * - Rate Limiting: 시스템 과부하 방지
 */
@Configuration
public class ResilienceConfig {
    
    /**
     * KOFIA 보고 서비스용 Circuit Breaker
     * 외부 API 장애 시 빠른 실패로 시스템 보호
     */
    @Bean
    public CircuitBreaker kofiaCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .failureRateThreshold(50)                    // 실패율 50% 이상 시 Open
            .waitDurationInOpenState(Duration.ofSeconds(60))  // 1분 후 Half-Open 시도
            .slidingWindowSize(10)                       // 최근 10번 호출 기준
            .minimumNumberOfCalls(5)                     // 최소 5번 호출 후 판단
            .slowCallRateThreshold(80)                   // 느린 호출 80% 이상 시 고려
            .slowCallDurationThreshold(Duration.ofSeconds(3)) // 3초 이상을 느린 호출로 판단
            .build();
        
        return CircuitBreaker.of("kofia-api", config);
    }
    
    /**
     * 데이터베이스 연결용 Retry 설정
     * 일시적 네트워크 장애 대응
     */
    @Bean
    public Retry databaseRetry() {
        RetryConfig config = RetryConfig.custom()
            .maxAttempts(3)
            .waitDuration(Duration.ofMillis(500))
            .retryOnException(throwable -> {
                // 데이터베이스 연결 오류만 재시도
                String message = throwable.getMessage();
                return message != null && (
                    message.contains("Connection") ||
                    message.contains("timeout") ||
                    message.contains("network")
                );
            })
            .build();
        
        return Retry.of("database", config);
    }
    
    /**
     * 거래 처리용 Circuit Breaker
     * 대량 거래 실패 시 시스템 보호
     */
    @Bean
    public CircuitBreaker tradingCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
            .failureRateThreshold(30)                    // 실패율 30% 이상 시 Open (더 민감)
            .waitDurationInOpenState(Duration.ofSeconds(30))  // 30초 후 Half-Open
            .slidingWindowSize(20)                       // 최근 20번 거래 기준
            .minimumNumberOfCalls(10)                    // 최소 10번 거래 후 판단
            .build();
        
        return CircuitBreaker.of("trading", config);
    }
}
