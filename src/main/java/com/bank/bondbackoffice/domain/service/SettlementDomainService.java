package com.bank.bondbackoffice.domain.service;

import com.bank.bondbackoffice.domain.entity.Settlement;
import com.bank.bondbackoffice.domain.entity.Transaction;
import java.time.LocalDate;
import java.util.List;

/**
 * 정산 도메인 서비스 인터페이스
 * 카카오뱅크 채권 백오피스의 DVP 정산 관련 핵심 비즈니스 로직
 * 
 * 주요 기능:
 * - DVP 정산 처리
 * - KSD/BOK-Wire+ 연계
 * - 정산 실패 재처리
 * - 정산 모니터링
 */
public interface SettlementDomainService {
    
    /**
     * 정산 생성 (거래 확인 후 자동 생성)
     * @param transaction 확인된 거래
     * @return 생성된 정산
     */
    Settlement createSettlement(Transaction transaction);
    
    /**
     * DVP 정산 처리 시작
     * @param settlementId 정산 ID
     * @return 처리 시작된 정산
     */
    Settlement startDvpProcessing(Long settlementId);
    
    /**
     * 증권 이동 완료 처리
     * @param settlementId 정산 ID
     * @param ksdReference KSD 참조번호
     * @return 업데이트된 정산
     */
    Settlement completeDelivery(Long settlementId, String ksdReference);
    
    /**
     * 자금 이동 완료 처리
     * @param settlementId 정산 ID
     * @param bokWireReference BOK-Wire+ 참조번호
     * @return 업데이트된 정산
     */
    Settlement completePayment(Long settlementId, String bokWireReference);
    
    /**
     * 정산 실패 처리
     * @param settlementId 정산 ID
     * @param failureReason 실패 사유
     * @return 실패 처리된 정산
     */
    Settlement failSettlement(Long settlementId, String failureReason);
    
    /**
     * 정산 재처리
     * @param settlementId 정산 ID
     * @return 재처리 성공 여부
     */
    boolean retrySettlement(Long settlementId);
    
    /**
     * 일괄 정산 처리 (T+1 정산일)
     * @param settlementDate 정산일
     * @return 처리된 정산 수
     */
    int processBatchSettlement(LocalDate settlementDate);
    
    /**
     * 정산 실패 건 일괄 재처리
     * @return 재처리된 정산 수
     */
    int retryFailedSettlements();
    
    /**
     * KSD 참조번호 생성
     * @param settlementDate 정산일
     * @return KSD 참조번호
     */
    String generateKsdReference(LocalDate settlementDate);
    
    /**
     * 정산 지연 알림 대상 조회
     * @param cutoffHours 임계 시간 (시간 단위)
     * @return 지연 정산 목록
     */
    List<Settlement> findDelayedSettlements(int cutoffHours);
    
    /**
     * 정산 완료율 계산
     * @param settlementDate 정산일
     * @return 완료율 (%)
     */
    double calculateSettlementCompletionRate(LocalDate settlementDate);
}
