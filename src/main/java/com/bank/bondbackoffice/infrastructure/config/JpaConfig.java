package com.bank.bondbackoffice.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA 설정
 * 카카오뱅크 채권 백오피스 JPA Auditing 및 기타 설정
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
    // JPA Auditing 활성화
    // @CreatedDate, @LastModifiedDate 자동 설정
}
