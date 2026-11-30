package com.USWCicrcleLink.server.profile.service;

import com.USWCicrcleLink.server.global.bucket4j.APIRateLimiter;
import com.USWCicrcleLink.server.global.bucket4j.RateLimitAction;
import com.USWCicrcleLink.server.global.exception.ExceptionType;
import com.USWCicrcleLink.server.global.exception.errortype.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 프로필 중복 확인(POST /profiles/duplication-check)의 요청 횟수 제한.
 *
 * 이 API는 로그인 없이 호출할 수 있고, 이름·학번·전화번호가 모두 맞는지 알려 준다.
 * 제한이 없으면 두 값을 아는 사람이 나머지 한 값을 하나씩 대입해 알아낼 수 있다
 * (예: 이름과 학번을 알고 전화번호를 대입).
 *
 * 그래서 확인 대상이 되는 학번과 전화번호마다 버킷을 따로 두고, 요청 한 건이 두 버킷에서
 * 토큰을 하나씩 쓰게 한다. 어느 값을 고정하고 대입하더라도 5분에 5번까지만 시도할 수 있다.
 *
 * RateLimiterAspect(@RateLimite)는 요청 하나에 키를 하나만 쓰므로, 키가 둘인 이 규칙은 따로 둔다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProfileDuplicationCheckLimiter {

    static final RateLimitAction ACTION = RateLimitAction.PROFILE_DUPLICATION_CHECK;

    private final APIRateLimiter apiRateLimiter;

    public void check(String studentNumber, String userHp) {
        // 한쪽이 이미 초과됐더라도 다른 쪽 토큰은 쓴다. 초과된 뒤의 시도도 횟수에 포함하기 위해서다.
        boolean studentNumberAllowed = apiRateLimiter.tryConsume(bucketId("sn", studentNumber), ACTION);
        boolean userHpAllowed = apiRateLimiter.tryConsume(bucketId("hp", userHp), ACTION);

        if (!studentNumberAllowed || !userHpAllowed) {
            log.debug("프로필 중복 확인 횟수 초과 - 학번 기준 통과: {}, 전화번호 기준 통과: {}", studentNumberAllowed, userHpAllowed);
            throw new RateLimitExceededException(ExceptionType.TOO_MANY_ATTEMPT);
        }
    }

    static String bucketId(String kind, String value) {
        return kind + ":" + value + ":" + ACTION.name();
    }
}
