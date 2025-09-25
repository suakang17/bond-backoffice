package com.bank.bondbackoffice.infrastructure.adapter.repository;

import com.bank.bondbackoffice.domain.repository.BondRepository;
import org.springframework.stereotype.Component;

/**
 * Bond Repository JPA 구현체 어댑터
 * 필요시 커스텀 쿼리 로직이나 복잡한 비즈니스 로직을 추가할 수 있음
 * 
 * 현재는 JPA Repository 인터페이스로 충분하므로 마커 클래스로 유지
 */
@Component
public class JpaBondRepository {
    
    // 향후 복잡한 조회 로직이나 네이티브 쿼리가 필요한 경우
    // 이 클래스에 구현 예정
    
    /**
     * 예시: 복합 조건 검색 (향후 확장용)
     * 
     * public List<Bond> findBondsWithComplexCriteria(BondSearchCriteria criteria) {
     *     // QueryDSL이나 Criteria API를 사용한 동적 쿼리 구현
     *     // 또는 네이티브 쿼리로 복잡한 조회 로직 구현
     * }
     */
}
