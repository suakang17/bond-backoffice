package com.bank.bondbackoffice.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManagerFactory;

/**
 * 트랜잭션 설정
 * 금융권 특성상 데이터 일관성이 매우 중요하므로 세밀한 트랜잭션 관리 필요
 */
@Configuration
@EnableTransactionManagement
public class TransactionConfig {
    
    /**
     * JPA 트랜잭션 매니저
     */
    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        JpaTransactionManager transactionManager = new JpaTransactionManager();
        transactionManager.setEntityManagerFactory(entityManagerFactory);
        
        // 금융권 특성: 엄격한 트랜잭션 타임아웃 설정
        transactionManager.setDefaultTimeout(30); // 30초
        transactionManager.setFailEarlyOnGlobalRollbackOnly(true);
        
        return transactionManager;
    }
    
    /**
     * 프로그래밍 방식 트랜잭션 템플릿
     * 복잡한 거래 로직에서 세밀한 트랜잭션 제어 필요 시 사용
     */
    @Bean
    public TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setTimeout(30);
        template.setIsolationLevel(TransactionTemplate.ISOLATION_READ_COMMITTED);
        return template;
    }
}
