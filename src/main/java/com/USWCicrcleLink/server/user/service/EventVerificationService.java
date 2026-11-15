package com.USWCicrcleLink.server.user.service;

import com.USWCicrcleLink.server.club.club.repository.ClubMembersRepository;
import com.USWCicrcleLink.server.global.exception.ExceptionType;
import com.USWCicrcleLink.server.global.exception.errortype.UserException;
import com.USWCicrcleLink.server.user.domain.EventVerification;
import com.USWCicrcleLink.server.user.domain.User;
import com.USWCicrcleLink.server.user.dto.EventVerifyResponse;
import com.USWCicrcleLink.server.user.repository.EventVerificationRepository;
import com.USWCicrcleLink.server.profile.repository.ProfileRepository;
import com.USWCicrcleLink.server.profile.domain.Profile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class EventVerificationService {

    private final EventVerificationRepository eventVerificationRepository;
    private final ProfileRepository profileRepository;
    private final ClubMembersRepository clubMembersRepository;

    // 이벤트 코드는 환경변수(EVENT_CODE) 또는 event.code 프로퍼티로만 주입한다.
    // 코드에 기본값을 두지 않으며, 설정되지 않으면 모든 인증 시도를 거절한다(기동은 막지 않음).
    private final String expectedEventCode;

    public EventVerificationService(EventVerificationRepository eventVerificationRepository,
                                    ProfileRepository profileRepository,
                                    ClubMembersRepository clubMembersRepository,
                                    @Value("${event.code:}") String expectedEventCode) {
        this.eventVerificationRepository = eventVerificationRepository;
        this.profileRepository = profileRepository;
        this.clubMembersRepository = clubMembersRepository;
        this.expectedEventCode = expectedEventCode;
        if (expectedEventCode == null || expectedEventCode.isBlank()) {
            log.warn("event.code가 설정되지 않았습니다. 이벤트 인증 요청은 모두 거절됩니다.");
        }
    }

    /**
     * 인증 여부 조회. 운영 DB의 유니크 제약(UK_event_user_club = user_uuid 단일)과 같은 기준인
     * "사용자당 1회"로 판단한다.
     */
    @Transactional(readOnly = true)
    public boolean checkStatus(User user) {
        return eventVerificationRepository.existsByUserUUID(user.getUserUUID());
    }

    @Transactional
    public EventVerifyResponse verify(User user, String code) {
        Profile profile = profileRepository.findByUser_UserUUID(user.getUserUUID())
                .orElseThrow(() -> {
                    log.warn("이벤트 인증 시도 - 프로필 없음. userUUID={}", user.getUserUUID());
                    return new UserException(ExceptionType.INVALID_INPUT);
                });

        Long profileId = profile.getProfileId();
        UUID clubUUID = findPrimaryClubUUID(user.getUserUUID(), profileId);

        // 이미 인증된 경우 (선조회: 대부분의 중복 요청은 여기서 걸러진다)
        if (eventVerificationRepository.existsByUserUUID(user.getUserUUID())) {
            log.debug("이미 인증된 상태 - userUUID={}", user.getUserUUID());
            throw new UserException(ExceptionType.EVENT_ALREADY_VERIFIED);
        }

        if (!isValidCode(code)) {
            throw new UserException(ExceptionType.INVALID_EVENT_CODE);
        }

        EventVerification saved;
        try {
            // IDENTITY 전략이라 save 시점에 INSERT가 나가지만, 의도를 분명히 하기 위해 flush까지 수행한다.
            saved = eventVerificationRepository.saveAndFlush(
                    EventVerification.create(
                            user.getUserUUID(),
                            clubUUID,
                            user.getUserId(),
                            profileId,
                            user.getUserAccount(),
                            user.getEmail()
                    )
            );
        } catch (DataIntegrityViolationException e) {
            // 선조회와 INSERT 사이에 같은 사용자의 동시 요청이 먼저 커밋된 경우: DB 유니크 제약이 최종 방어한다.
            log.debug("동시 인증 요청으로 유니크 제약 위반 - userUUID={}", user.getUserUUID());
            throw new UserException(ExceptionType.EVENT_ALREADY_VERIFIED);
        }

        log.info("이벤트 인증 완료 - userUUID={}, clubUUID={}", user.getUserUUID(), clubUUID);
        return new EventVerifyResponse(clubUUID, true, saved.getVerifiedAt());
    }

    /**
     * 설정된 코드와 비교한다. 코드가 설정되지 않았으면 항상 false.
     * 문자열 비교 시간이 일치 길이에 따라 달라지지 않도록 MessageDigest.isEqual을 쓴다.
     */
    private boolean isValidCode(String code) {
        if (expectedEventCode == null || expectedEventCode.isBlank() || code == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedEventCode.getBytes(StandardCharsets.UTF_8),
                code.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * 사용자가 가장 먼저 가입한 동아리 UUID (ClubMembersRepository가 가입 순으로 정렬해 반환).
     */
    private UUID findPrimaryClubUUID(UUID userUUID, Long profileId) {
        List<UUID> clubUUIDs = clubMembersRepository.findClubUUIDsByProfileId(profileId);
        if (clubUUIDs.isEmpty()) {
            log.warn("이벤트 인증 시도 - 연결된 동아리 없음. userUUID={}, profileId={}", userUUID, profileId);
            throw new UserException(ExceptionType.INVALID_INPUT);
        }
        return clubUUIDs.get(0);
    }
}
