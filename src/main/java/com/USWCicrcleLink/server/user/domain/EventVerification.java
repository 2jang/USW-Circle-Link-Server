package com.USWCicrcleLink.server.user.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "event_verification_table",
        // 운영 DB DDL과 일치시킴: 제약 이름은 과거 이름(UK_event_user_club)을 유지하지만 실제 컬럼은 user_uuid 단일이다.
        // 즉 "사용자당 1회 인증"이 DB 레벨 규칙이다.
        uniqueConstraints = {
                @UniqueConstraint(name = "UK_event_user_club", columnNames = {"user_uuid"})
        }
)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_verification_id", nullable = false)
    private Long id;

    @Column(name = "user_uuid", nullable = false, columnDefinition = "BINARY(16)")
    private UUID userUUID;

    @Column(name = "club_uuid", nullable = false, columnDefinition = "BINARY(16)")
    private UUID clubUUID;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "profile_id")
    private Long profileId;

    @Column(name = "user_account", nullable = false, length = 20)
    private String userAccount;

    @Column(name = "email", nullable = false, length = 30)
    private String email;

    @Column(name = "verified", nullable = false, columnDefinition = "bit(1)")
    private boolean verified;

    @Column(name = "verified_at", nullable = false)
    private LocalDateTime verifiedAt;

    public static EventVerification create(UUID userUUID, UUID clubUUID, Long userId, Long profileId, String userAccount, String email) {
        return EventVerification.builder()
                .userUUID(userUUID)
                .clubUUID(clubUUID)
                .userId(userId)
                .profileId(profileId)
                .userAccount(userAccount)
                .email(email)
                .verified(true)
                .verifiedAt(LocalDateTime.now())
                .build();
    }
}
