package com.USWCicrcleLink.server.aplict.domain;

import com.USWCicrcleLink.server.club.club.domain.Club;
import com.USWCicrcleLink.server.profile.domain.Profile;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
// 운영 DB DDL과 일치: active_flag(미처리일 때만 1, 처리 후 NULL) 생성 컬럼에 유니크를 걸어
// MySQL에 없는 부분 유니크 인덱스를 흉내낸다. → (동아리, 지원자)당 "미처리 지원서"만 1건, 처리된 과거 이력은 여러 건 허용.
@Table(name = "APLICT_TABLE",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_aplict_active", columnNames = {"club_id", "profile_id", "active_flag"})
        }
)
public class Aplict {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "aplict_id")
    private Long aplictId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id", nullable = false)
    private Club club;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", nullable = false)
    private Profile profile;

    @Builder.Default
    @Column(name = "aplict_uuid", nullable = false, unique = true, updatable = false)
    private UUID aplictUUID = UUID.randomUUID();

    @Column(name = "aplict_submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "aplict_status", nullable = false, length = 10)
    private AplictStatus aplictStatus = AplictStatus.WAIT;

    @Column(name = "aplict_checked")
    private boolean checked;

    @Column(name = "aplict_delete_date")
    private LocalDateTime deleteDate;

    // DB가 계산하는 읽기 전용 컬럼 (애플리케이션은 쓰지 않는다). 운영 DDL과 같은 정의.
    @Column(name = "active_flag", insertable = false, updatable = false,
            columnDefinition = "tinyint GENERATED ALWAYS AS ((case when (aplict_checked = 0x00) then 1 else NULL end)) STORED")
    private Integer activeFlag;

    @PrePersist
    public void generateUUID() {
        if (this.aplictUUID == null) {
            this.aplictUUID = UUID.randomUUID();
        }
    }

    public void updateAplictStatus(AplictStatus newStatus, boolean checked, LocalDateTime deleteDate) {
        this.aplictStatus = newStatus;
        this.checked = checked;
        this.deleteDate = deleteDate;
    }

    public void updateFailedAplictStatus(AplictStatus newStatus) {
        this.aplictStatus = newStatus;
    }
}