package com.USWCicrcleLink.server.user.service;

import com.USWCicrcleLink.server.club.club.repository.ClubMembersRepository;
import com.USWCicrcleLink.server.global.exception.ExceptionType;
import com.USWCicrcleLink.server.global.exception.errortype.UserException;
import com.USWCicrcleLink.server.global.security.jwt.domain.Role;
import com.USWCicrcleLink.server.profile.domain.Profile;
import com.USWCicrcleLink.server.profile.repository.ProfileRepository;
import com.USWCicrcleLink.server.user.domain.EventVerification;
import com.USWCicrcleLink.server.user.domain.User;
import com.USWCicrcleLink.server.user.dto.EventVerifyResponse;
import com.USWCicrcleLink.server.user.repository.EventVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class EventVerificationServiceTest {

    private static final String EVENT_CODE = "4821";

    @Mock
    private EventVerificationRepository eventVerificationRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private ClubMembersRepository clubMembersRepository;

    private EventVerificationService service;

    private User user;
    private Profile profile;
    private final UUID firstClub = UUID.randomUUID();
    private final UUID secondClub = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new EventVerificationService(eventVerificationRepository, profileRepository, clubMembersRepository, EVENT_CODE);
        user = User.builder()
                .userId(1L)
                .userUUID(UUID.randomUUID())
                .userAccount("tester01")
                .email("tester01")
                .role(Role.USER)
                .build();
        profile = Profile.builder().profileId(10L).user(user).build();
    }

    private void givenProfileWithClubs(UUID... clubs) {
        given(profileRepository.findByUser_UserUUID(user.getUserUUID())).willReturn(Optional.of(profile));
        given(clubMembersRepository.findClubUUIDsByProfileId(10L)).willReturn(List.of(clubs));
    }

    @Test
    @DisplayName("올바른 코드로 첫 인증하면 가입 순 첫 동아리 기준으로 저장된다")
    void verify_success_savesWithFirstClub() {
        givenProfileWithClubs(firstClub, secondClub);
        given(eventVerificationRepository.existsByUserUUID(user.getUserUUID())).willReturn(false);
        given(eventVerificationRepository.saveAndFlush(any(EventVerification.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        EventVerifyResponse response = service.verify(user, EVENT_CODE);

        ArgumentCaptor<EventVerification> captor = ArgumentCaptor.forClass(EventVerification.class);
        verify(eventVerificationRepository).saveAndFlush(captor.capture());
        EventVerification saved = captor.getValue();
        assertThat(saved.getUserUUID()).isEqualTo(user.getUserUUID());
        assertThat(saved.getClubUUID()).isEqualTo(firstClub);
        assertThat(saved.getProfileId()).isEqualTo(10L);
        assertThat(response.getClubUUID()).isEqualTo(firstClub);
        assertThat(response.isFirstVerify()).isTrue();
        assertThat(response.getVerifiedAt()).isNotNull();
    }

    @Test
    @DisplayName("이미 인증한 사용자는 코드와 관계없이 EVENT_ALREADY_VERIFIED, 저장하지 않는다")
    void verify_alreadyVerified() {
        givenProfileWithClubs(firstClub);
        given(eventVerificationRepository.existsByUserUUID(user.getUserUUID())).willReturn(true);

        assertThatThrownBy(() -> service.verify(user, EVENT_CODE))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.EVENT_ALREADY_VERIFIED);
        verify(eventVerificationRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("틀린 코드는 INVALID_EVENT_CODE, 저장하지 않는다")
    void verify_wrongCode() {
        givenProfileWithClubs(firstClub);
        given(eventVerificationRepository.existsByUserUUID(user.getUserUUID())).willReturn(false);

        assertThatThrownBy(() -> service.verify(user, "0000"))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.INVALID_EVENT_CODE);
        verify(eventVerificationRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("이벤트 코드가 설정되지 않았으면 어떤 코드도 통과하지 못한다 (하드코딩 기본값 없음)")
    void verify_codeNotConfigured_rejectsEverything() {
        service = new EventVerificationService(eventVerificationRepository, profileRepository, clubMembersRepository, "");
        givenProfileWithClubs(firstClub);
        given(eventVerificationRepository.existsByUserUUID(user.getUserUUID())).willReturn(false);

        assertThatThrownBy(() -> service.verify(user, ""))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.INVALID_EVENT_CODE);
        assertThatThrownBy(() -> service.verify(user, "1115"))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.INVALID_EVENT_CODE);
    }

    @Test
    @DisplayName("선조회 후 동시 요청이 먼저 커밋돼 유니크 제약 위반이 나면 EVENT_ALREADY_VERIFIED로 변환한다")
    void verify_concurrentDuplicate_translatesConstraintViolation() {
        givenProfileWithClubs(firstClub);
        given(eventVerificationRepository.existsByUserUUID(user.getUserUUID())).willReturn(false);
        given(eventVerificationRepository.saveAndFlush(any(EventVerification.class)))
                .willThrow(new DataIntegrityViolationException("Duplicate entry for key 'UK_event_user_club'"));

        assertThatThrownBy(() -> service.verify(user, EVENT_CODE))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.EVENT_ALREADY_VERIFIED);
    }

    @Test
    @DisplayName("소속 동아리가 없으면 INVALID_INPUT")
    void verify_noClub() {
        givenProfileWithClubs();

        assertThatThrownBy(() -> service.verify(user, EVENT_CODE))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.INVALID_INPUT);
    }

    @Test
    @DisplayName("프로필이 없으면 INVALID_INPUT")
    void verify_noProfile() {
        given(profileRepository.findByUser_UserUUID(user.getUserUUID())).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.verify(user, EVENT_CODE))
                .isInstanceOf(UserException.class)
                .extracting("exceptionType").isEqualTo(ExceptionType.INVALID_INPUT);
    }

    @Test
    @DisplayName("상태 조회는 사용자 기준(운영 DB 유니크 제약과 동일)으로 판단한다")
    void checkStatus_byUser() {
        given(eventVerificationRepository.existsByUserUUID(user.getUserUUID())).willReturn(true);

        assertThat(service.checkStatus(user)).isTrue();
    }
}
