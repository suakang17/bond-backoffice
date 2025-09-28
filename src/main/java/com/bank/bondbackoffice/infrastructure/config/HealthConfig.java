package com.bank.bondbackoffice.infrastructure.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 시스템 헬스체크 설정
 * 금융권 특성상 세밀한 상태 모니터링 필요
 */
@Configuration
public class HealthConfig {
    
    /**
     * 데이터베이스 연결 상태 체크
     */
    @Bean
    public HealthIndicator databaseHealthIndicator(JdbcTemplate jdbcTemplate) {
        return () -> {
            try {
                jdbcTemplate.queryForObject("SELECT 1", Integer.class);
                return Health.up()
                    .withDetail("database", "MySQL 연결 정상")
                    .withDetail("query_time", System.currentTimeMillis())
                    .build();
            } catch (Exception e) {
                return Health.down()
                    .withDetail("database", "MySQL 연결 실패")
                    .withDetail("error", e.getMessage())
                    .build();
            }
        };
    }
    
    /**
     * 거래 시스템 상태 체크
     */
    @Bean
    public HealthIndicator tradingSystemHealthIndicator() {
        return () -> {
            try {
                // 간단한 거래 시스템 상태 체크 (예: 메모리 사용량, 처리 대기 건수 등)
                Runtime runtime = Runtime.getRuntime();
                long totalMemory = runtime.totalMemory();
                long freeMemory = runtime.freeMemory();
                long usedMemory = totalMemory - freeMemory;
                double memoryUsage = (double) usedMemory / totalMemory * 100;
                
                Status status = memoryUsage > 90 ? Status.DOWN :
                               memoryUsage > 70 ? new Status("DEGRADED", "메모리 사용량 높음") : Status.UP;
                
                return Health.status(status)
                    .withDetail("memory_usage_percent", String.format("%.1f%%", memoryUsage))
                    .withDetail("total_memory_mb", totalMemory / 1024 / 1024)
                    .withDetail("free_memory_mb", freeMemory / 1024 / 1024)
                    .build();
                    
            } catch (Exception e) {
                return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
            }
        };
    }
    
    /**
     * KOFIA 보고 시스템 연결 상태 체크
     */
    @Bean
    public HealthIndicator kofiaConnectionHealthIndicator() {
        return () -> {
            try {
                // 실제로는 KOFIA API 연결 테스트
                // 여기서는 시뮬레이션
                boolean kofiaAvailable = checkKofiaConnection();
                
                if (kofiaAvailable) {
                    return Health.up()
                        .withDetail("kofia", "보고 시스템 연결 정상")
                        .withDetail("last_check", System.currentTimeMillis())
                        .build();
                } else {
                    return Health.down()
                        .withDetail("kofia", "보고 시스템 연결 불가")
                        .withDetail("impact", "거래 보고 지연 가능")
                        .build();
                }
            } catch (Exception e) {
                return Health.down()
                    .withDetail("kofia", "연결 체크 실패")
                    .withDetail("error", e.getMessage())
                    .build();
            }
        };
    }
    
    private boolean checkKofiaConnection() {
        // 실제 KOFIA API 연결 테스트 로직
        // 현재는 시뮬레이션으로 95% 확률로 성공
        return Math.random() > 0.05;
    }
}
