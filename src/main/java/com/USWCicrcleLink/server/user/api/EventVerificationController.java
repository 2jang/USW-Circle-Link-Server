package com.USWCicrcleLink.server.user.api;

import com.USWCicrcleLink.server.global.response.ApiResponse;
import com.USWCicrcleLink.server.global.bucket4j.RateLimite;
import com.USWCicrcleLink.server.global.security.details.CustomUserDetails;
import com.USWCicrcleLink.server.user.domain.User;
import com.USWCicrcleLink.server.user.dto.EventVerifyRequest;
import com.USWCicrcleLink.server.user.dto.EventStatusResponse;
import com.USWCicrcleLink.server.user.dto.EventVerifyResponse;
import com.USWCicrcleLink.server.user.service.EventVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/event")
@RequiredArgsConstructor
public class EventVerificationController {

    private final EventVerificationService eventVerificationService;

    // 상태 조회: 현재 사용자의 이벤트 인증 여부 (사용자당 1회 기준)
    @GetMapping("/status")
    public ApiResponse<EventStatusResponse> status(@AuthenticationPrincipal CustomUserDetails userDetails) {
        User user = userDetails.user();
        boolean verified = eventVerificationService.checkStatus(user);
        return new ApiResponse<>("이벤트 인증 상태 조회", new EventStatusResponse(verified));
    }

    // 코드 검증: 로그인 사용자 본인 기준. 소속 동아리는 서버가 프로필로 조회한다.
    @PostMapping("/verify")
    @RateLimite(action = "EVENT_VERIFY")
    public ApiResponse<EventVerifyResponse> verify(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody EventVerifyRequest request
    ) {
        User user = userDetails.user();
        EventVerifyResponse response = eventVerificationService.verify(user, request.getCode());
        return new ApiResponse<>("이벤트 인증 완료", response);
    }
}
