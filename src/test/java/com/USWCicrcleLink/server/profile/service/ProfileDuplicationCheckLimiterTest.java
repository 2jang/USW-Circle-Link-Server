package com.USWCicrcleLink.server.profile.service;

import com.USWCicrcleLink.server.global.bucket4j.APIRateLimiter;
import com.USWCicrcleLink.server.global.bucket4j.RateLimitAction;
import com.USWCicrcleLink.server.global.exception.ExceptionType;
import com.USWCicrcleLink.server.global.exception.errortype.RateLimitExceededException;
import io.github.bucket4j.Bucket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * 프로필 중복 확인의 요청 횟수 제한 검증.
 * Redis 없이 실행한다. 횟수를 세는 테스트는 키마다 실제 Bucket4j 버킷(메모리)을 만들어,
 * 운영 설정(RateLimitAction.PROFILE_DUPLICATION_CHECK)과 같은 한도로 동작하게 한다.
 */
@ExtendWith(MockitoExtension.class)
class ProfileDuplicationCheckLimiterTest {

    private static final RateLimitAction ACTION = RateLimitAction.PROFILE_DUPLICATION_CHECK;

    @Mock
    private APIRateLimiter apiRateLimiter;

    private ProfileDuplicationCheckLimiter limiter;

    @BeforeEach
    void setUp() {
        limiter = new ProfileDuplicationCheckLimiter(apiRateLimiter);
    }

    private void givenInMemoryBuckets() {
        Map<String, Bucket> buckets = new HashMap<>();
        given(apiRateLimiter.tryConsume(anyString(), any(RateLimitAction.class))).willAnswer(invocation -> {
            String bucketId = invocation.getArgument(0);
            RateLimitAction action = invocation.getArgument(1);
            return buckets
                    .computeIfAbsent(bucketId, key -> Bucket.builder().addLimit(action.getLimit()).build())
                    .tryConsume(1);
        });
    }

    private void assertTooManyAttempts(String studentNumber, String userHp) {
        assertThatThrownBy(() -> limiter.check(studentNumber, userHp))
                .isInstanceOf(RateLimitExceededException.class)
                .extracting("exceptionType")
                .isEqualTo(ExceptionType.TOO_MANY_ATTEMPT);
    }

    @Test
    @DisplayName("요청 한 건은 학번 버킷과 전화번호 버킷에서 토큰을 하나씩 쓴다")
    void consumesFromBothBuckets() {
        given(apiRateLimiter.tryConsume(anyString(), any(RateLimitAction.class))).willReturn(true);

        limiter.check("20231234", "01012345678");

        verify(apiRateLimiter).tryConsume("sn:20231234:PROFILE_DUPLICATION_CHECK", ACTION);
        verify(apiRateLimiter).tryConsume("hp:01012345678:PROFILE_DUPLICATION_CHECK", ACTION);
    }

    @Test
    @DisplayName("같은 학번에 전화번호를 바꿔 가며 확인하면 6번째부터 거절한다")
    void rejectsPhoneNumberGuessingForOneStudentNumber() {
        givenInMemoryBuckets();

        for (int i = 0; i < 5; i++) {
            String userHp = "0101234000" + i;
            assertThatCode(() -> limiter.check("20231234", userHp)).doesNotThrowAnyException();
        }

        assertTooManyAttempts("20231234", "01012340005");
    }

    @Test
    @DisplayName("같은 전화번호에 학번을 바꿔 가며 확인하면 6번째부터 거절한다")
    void rejectsStudentNumberGuessingForOnePhoneNumber() {
        givenInMemoryBuckets();

        for (int i = 0; i < 5; i++) {
            String studentNumber = "2023000" + i;
            assertThatCode(() -> limiter.check(studentNumber, "01012345678")).doesNotThrowAnyException();
        }

        assertTooManyAttempts("20230005", "01012345678");
    }

    @Test
    @DisplayName("한 학번이 한도를 넘어도 다른 학번과 다른 전화번호의 확인은 통과한다")
    void doesNotAffectOtherTargets() {
        givenInMemoryBuckets();

        for (int i = 0; i < 5; i++) {
            limiter.check("20231234", "0101234000" + i);
        }
        assertTooManyAttempts("20231234", "01012340005");

        assertThatCode(() -> limiter.check("20239999", "01099998888")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("학번 버킷이 한도를 넘었어도 전화번호 버킷의 토큰은 쓴다")
    void stillConsumesPhoneBucketWhenStudentNumberIsOverLimit() {
        given(apiRateLimiter.tryConsume(startsWith("sn:"), any(RateLimitAction.class))).willReturn(false);
        given(apiRateLimiter.tryConsume(startsWith("hp:"), any(RateLimitAction.class))).willReturn(true);

        assertTooManyAttempts("20231234", "01012345678");

        verify(apiRateLimiter).tryConsume("hp:01012345678:PROFILE_DUPLICATION_CHECK", ACTION);
    }
}
