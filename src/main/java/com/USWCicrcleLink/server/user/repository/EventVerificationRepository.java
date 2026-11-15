package com.USWCicrcleLink.server.user.repository;

import com.USWCicrcleLink.server.user.domain.EventVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EventVerificationRepository extends JpaRepository<EventVerification, Long> {
    // 운영 DB 유니크 제약(UK_event_user_club)이 user_uuid 단일 컬럼이므로 "사용자당 1회" 기준으로 조회한다.
    boolean existsByUserUUID(UUID userUUID);
}
