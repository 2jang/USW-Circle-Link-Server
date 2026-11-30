package com.USWCicrcleLink.server.profile.api;

import com.USWCicrcleLink.server.global.exception.ExceptionType;
import com.USWCicrcleLink.server.global.exception.errortype.RateLimitExceededException;
import com.USWCicrcleLink.server.global.response.ApiResponse;
import com.USWCicrcleLink.server.profile.dto.ProfileDuplicationCheckRequest;
import com.USWCicrcleLink.server.profile.dto.ProfileDuplicationCheckResponse;
import com.USWCicrcleLink.server.profile.service.ProfileDuplicationCheckLimiter;
import com.USWCicrcleLink.server.profile.service.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * POST /profiles/duplication-check 가 조회보다 요청 횟수 확인을 먼저 하는지 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class ProfileDuplicationCheckApiTest {

    private static final String USER_NAME = "김수원";
    private static final String STUDENT_NUMBER = "20231234";
    private static final String USER_HP = "01012345678";

    @Mock
    private ProfileService profileService;
    @Mock
    private ProfileDuplicationCheckLimiter duplicationCheckLimiter;

    private ProfileController controller;

    @BeforeEach
    void setUp() {
        controller = new ProfileController(profileService, duplicationCheckLimiter);
    }

    private ProfileDuplicationCheckRequest request() {
        ProfileDuplicationCheckRequest request = new ProfileDuplicationCheckRequest();
        request.setUserName(USER_NAME);
        request.setStudentNumber(STUDENT_NUMBER);
        request.setUserHp(USER_HP);
        return request;
    }

    @Test
    @DisplayName("요청 횟수 확인을 통과한 뒤에 조회하고, 조회 결과를 그대로 돌려준다")
    void checksLimitBeforeLookup() {
        ProfileDuplicationCheckResponse expected =
                new ProfileDuplicationCheckResponse(false, "NOT_FOUND", false, List.of(), null, null);
        given(profileService.checkProfileDuplication(USER_NAME, STUDENT_NUMBER, USER_HP, null)).willReturn(expected);

        ApiResponse<ProfileDuplicationCheckResponse> response = controller.checkDuplication(request());

        assertThat(response.getData()).isSameAs(expected);
        InOrder inOrder = inOrder(duplicationCheckLimiter, profileService);
        inOrder.verify(duplicationCheckLimiter).check(STUDENT_NUMBER, USER_HP);
        inOrder.verify(profileService).checkProfileDuplication(USER_NAME, STUDENT_NUMBER, USER_HP, null);
    }

    @Test
    @DisplayName("요청 횟수를 넘으면 프로필을 조회하지 않고 거절한다")
    void doesNotLookUpWhenOverLimit() {
        willThrow(new RateLimitExceededException(ExceptionType.TOO_MANY_ATTEMPT))
                .given(duplicationCheckLimiter).check(STUDENT_NUMBER, USER_HP);

        assertThatThrownBy(() -> controller.checkDuplication(request()))
                .isInstanceOf(RateLimitExceededException.class);

        verify(profileService, never()).checkProfileDuplication(any(), any(), any(), any());
    }
}
