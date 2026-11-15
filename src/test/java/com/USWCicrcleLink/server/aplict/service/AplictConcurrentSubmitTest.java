package com.USWCicrcleLink.server.aplict.service;

import com.USWCicrcleLink.server.aplict.domain.AplictStatus;
import com.USWCicrcleLink.server.aplict.repository.AplictRepository;
import com.USWCicrcleLink.server.club.club.domain.Club;
import com.USWCicrcleLink.server.club.club.domain.Department;
import com.USWCicrcleLink.server.club.club.repository.ClubRepository;
import com.USWCicrcleLink.server.global.exception.ExceptionType;
import com.USWCicrcleLink.server.global.exception.errortype.BaseException;
import com.USWCicrcleLink.server.global.s3File.Service.S3FileUploadService;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.USWCicrcleLink.server.global.security.details.CustomUserDetails;
import com.USWCicrcleLink.server.global.security.jwt.domain.Role;
import com.USWCicrcleLink.server.profile.domain.MemberType;
import com.USWCicrcleLink.server.profile.domain.Profile;
import com.USWCicrcleLink.server.profile.repository.ProfileRepository;
import com.USWCicrcleLink.server.user.domain.User;
import com.USWCicrcleLink.server.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 같은 사용자가 같은 동아리에 동시에 지원서를 제출할 때, 선조회(checkIfCanApply)만으로는 막을 수 없는 race를
 * 운영 DDL과 같은 부분 유니크 제약(uk_aplict_active + active_flag 생성 컬럼)이 최종 방어하는지 검증한다.
 *
 * - 실제 MySQL 8.0 컨테이너 사용 (운영 DB와 같은 메이저 버전)
 * - 테스트 트랜잭션을 끄고(NOT_SUPPORTED) AplictService의 @Transactional 경계를 그대로 사용
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(AplictService.class)
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AplictConcurrentSubmitTest {

    private static final int THREADS = 20;

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0.35");

    // ClubRepositoryCustomImpl(동아리 삭제 시 S3 정리)가 주입받는 빈. 이 테스트 경로에서는 호출되지 않는다.
    @MockBean S3FileUploadService s3FileUploadService;

    @Autowired AplictService aplictService;
    @Autowired AplictRepository aplictRepository;
    @Autowired ClubRepository clubRepository;
    @Autowired ProfileRepository profileRepository;
    @Autowired UserRepository userRepository;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired PlatformTransactionManager transactionManager;

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        jdbcTemplate.execute("DELETE FROM aplict_table");
        jdbcTemplate.execute("DELETE FROM profile_table");
        jdbcTemplate.execute("DELETE FROM user_table");
        jdbcTemplate.execute("DELETE FROM club_table");
    }

    @Test
    @DisplayName("같은 사용자의 동시 제출 20건 → 1건만 저장되고 19건은 ALREADY_APPLIED")
    void concurrentSubmit_onlyOneSucceeds() throws Exception {
        Club club = saveClub("동시성동아리");
        User user = saveUserWithProfile("racer01", "20240001", "01011112222");

        Map<String, Long> outcome = submitConcurrently(user, club.getClubUUID(), THREADS);

        assertThat(outcome.getOrDefault("SUCCESS", 0L)).isEqualTo(1L);
        assertThat(outcome.getOrDefault(ExceptionType.ALREADY_APPLIED.name(), 0L)).isEqualTo(THREADS - 1L);
        assertThat(outcome.keySet()).containsOnly("SUCCESS", ExceptionType.ALREADY_APPLIED.name());
        assertThat(countAplict(club)).isEqualTo(1);
    }

    @Test
    @DisplayName("처리 완료(checked=true)된 지원서는 제약에서 빠져, 재모집 시 재지원이 가능하다")
    void processedApplication_allowsReapply() throws Exception {
        Club club = saveClub("재모집동아리");
        User user = saveUserWithProfile("racer02", "20240002", "01033334444");

        submitAs(user, club.getClubUUID());
        markAllProcessed(club);

        // 재지원도 동시에 몰리면 다시 1건만 허용되어야 한다
        Map<String, Long> outcome = submitConcurrently(user, club.getClubUUID(), THREADS);

        assertThat(outcome.getOrDefault("SUCCESS", 0L)).isEqualTo(1L);
        assertThat(countAplict(club)).isEqualTo(2); // 처리된 과거 이력 1 + 새 미처리 1
    }

    @Test
    @DisplayName("DB 제약 단독 검증: 미처리 지원서를 직접 2건 넣으면 두 번째 INSERT가 거부된다")
    void dbConstraint_rejectsSecondPendingRow() {
        Club club = saveClub("제약동아리");
        User user = saveUserWithProfile("racer03", "20240003", "01055556666");
        Profile profile = profileRepository.findByUser_UserUUID(user.getUserUUID()).orElseThrow();

        insertPendingAplict(club.getClubId(), profile.getProfileId());

        assertThat(org.assertj.core.api.Assertions.catchThrowable(
                () -> insertPendingAplict(club.getClubId(), profile.getProfileId())))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class)
                .hasMessageContaining("uk_aplict_active");
    }

    // ---------------------------------------------------------------- helpers

    private Map<String, Long> submitConcurrently(User user, UUID clubUUID, int threads) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                authenticate(user);
                ready.countDown();
                start.await();
                try {
                    aplictService.submitAplict(clubUUID);
                    return "SUCCESS";
                } catch (BaseException e) {
                    return e.getExceptionType().name();
                } catch (Exception e) {
                    return "UNEXPECTED:" + e.getClass().getSimpleName();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            }));
        }

        ready.await(10, TimeUnit.SECONDS);
        start.countDown();

        List<String> results = new ArrayList<>();
        for (Future<String> f : futures) {
            results.add(f.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();
        return results.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    private void submitAs(User user, UUID clubUUID) {
        authenticate(user);
        try {
            aplictService.submitAplict(clubUUID);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void authenticate(User user) {
        CustomUserDetails details = new CustomUserDetails(user, List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
    }

    private Club saveClub(String name) {
        return clubRepository.save(Club.builder()
                .clubName(name)
                .leaderName("회장")
                .leaderHp("01000000000")
                .department(Department.ACADEMIC)
                .clubRoomNumber("101")
                .build());
    }

    private User saveUserWithProfile(String account, String studentNumber, String hp) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            User user = userRepository.save(User.builder()
                    .userAccount(account)
                    .userPw("{noop}irrelevant")
                    .email(account + "@suwon.ac.kr")
                    .role(Role.USER)
                    .build());
            profileRepository.save(Profile.builder()
                    .user(user)
                    .userName("지원자")
                    .studentNumber(studentNumber)
                    .userHp(hp)
                    .major("컴퓨터학부")
                    .profileCreatedAt(LocalDateTime.now())
                    .profileUpdatedAt(LocalDateTime.now())
                    .memberType(MemberType.REGULARMEMBER)
                    .build());
            return user;
        });
    }

    private void markAllProcessed(Club club) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                aplictRepository.findAll().stream()
                        .filter(a -> a.getClub().getClubId().equals(club.getClubId()))
                        .forEach(a -> a.updateAplictStatus(AplictStatus.FAIL, true, LocalDateTime.now().plusDays(4))));
    }

    private void insertPendingAplict(Long clubId, Long profileId) {
        jdbcTemplate.update(
                "INSERT INTO aplict_table (club_id, profile_id, aplict_uuid, aplict_submitted_at, aplict_status, aplict_checked) " +
                        "VALUES (?, ?, UUID_TO_BIN(UUID()), NOW(6), 'WAIT', 0)",
                clubId, profileId);
    }

    private int countAplict(Club club) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM aplict_table WHERE club_id = ?", Integer.class, club.getClubId());
        return count == null ? 0 : count;
    }
}
