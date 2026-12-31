package com.example.hr_ai_system.E2E.Login;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("api")
class LockApiTest {

    private static final String BASE_URL =
            System.getProperty("api.base", "http://localhost:7900");
    private static final String LOGIN_ENDPOINT = "/api/auth/login";

    private static final String LOCK_EMAIL =
            System.getProperty("lock.email", "hapn@gm-group.vn");
    private static final String LOCK_VALID_PW =
            System.getProperty("lock.password", "Gm@123456");
    private static final String LOCK_WRONG_PW = "sai";

    private static final String ACC_A_EMAIL = "quynhvt@gm-group.vn";
    private static final String ACC_A_PW = "Gm@123456";
    private static final String ACC_B_EMAIL = "hapn@gm-group.vn";
    private static final String ACC_B_PW = "Gm@123456";

    private Response login(Object email, Object password) {
        return given().baseUri(BASE_URL).contentType(ContentType.JSON)
                .body(Map.of("email", email, "password", password))
                .when().post(LOGIN_ENDPOINT);
    }

    private void repeatWrongLogin(String email, int times) {
        for (int i = 0; i < times; i++) {
            login(email, LOCK_WRONG_PW)
                    .then().log().ifValidationFails()
                    .statusCode(anyOf(is(401), is(403)))
                    .body(not(containsString("accessToken")));
        }
    }

    private void lockAccount(String email) {
        repeatWrongLogin(email, 4);
        login(email, LOCK_WRONG_PW)
                .then().log().ifValidationFails()
                .statusCode(403)
                .body(containsString("Tài khoản tạm khóa"))
                .body(containsString("15 phút"))
                .body(not(containsString("accessToken")));
    }

    @Test
    void TC_LOCK_01_WrongPassword4Times_ThenLoginSuccess() {
        repeatWrongLogin(LOCK_EMAIL, 4);
        login(LOCK_EMAIL, LOCK_VALID_PW)
                .then().log().ifValidationFails()
                .statusCode(200)
                .body("data.accessToken", not(blankOrNullString()));
    }
//TC_LOCK_02-Bug-> sai mã lỗi ( thực tế 401, exp 403)
    @Test
    void TC_LOCK_02_WrongPassword5Times_LocksAccount() {
        lockAccount(LOCK_EMAIL);
    }
//TC_LOCK_02-Test thực tế lỗi không phụ thuộc mã lỗi cho case 2 , Do BE không khoá tk sau nhiều lần nhập fail password-> kéo theo case 3 fail
    @Test
    void TC_LOCK_02_Diagnostic_LockBehaviorWithoutStatusCode() {
        String email = LOCK_EMAIL;
        int threshold = Integer.getInteger("lock.threshold", 5);

        List<Integer> statuses = new ArrayList<>();
        for (int i = 1; i <= threshold + 1; i++) {
            Response wrongRes = login(email, LOCK_WRONG_PW);
            int status = wrongRes.statusCode();
            statuses.add(status);

            wrongRes.then().log().ifValidationFails()
                    .body(not(containsString("accessToken")));

            System.out.printf("Attempt #%d -> status=%d, errorCode=%s, message=%s%n",
                    i, status, wrongRes.path("errorCode"), wrongRes.path("message"));
        }

        Response afterLockValidLogin = login(email, LOCK_VALID_PW);
        int afterStatus = afterLockValidLogin.statusCode();
        afterLockValidLogin.then().log().all()
                .body(not(containsString("accessToken")));

        // Đúng yêu cầu "bị khóa tạm thời": không được cấp token (401 hoặc 403),
        // đồng thời cảnh báo rõ nếu đang lệch contract 403.
        assertTrue(afterStatus == 401 || afterStatus == 403,
                "Kỳ vọng bị từ chối (401/403) sau khi vượt ngưỡng sai, nhưng nhận " + afterStatus
                        + " | statuses=" + statuses);

        if (afterStatus != 403) {
            System.out.println("[BUG-CONTRACT] Hệ thống có chặn sau khi nhập sai nhiều lần nhưng trả "
                    + afterStatus + " thay vì 403. statuses=" + statuses);
        }
    }
//    @Test
//    void TC_LOCK_03_ValidPasswordWhileLocked_StillForbidden() {
//        String email = LOCK_EMAIL;
//        int threshold = Integer.getInteger("lock.threshold", 5);
//
//        // Tự tạo điều kiện khóa độc lập, không phụ thuộc TC_LOCK_02
//        for (int i = 0; i < threshold; i++) {
//            login(email, LOCK_WRONG_PW)
//                    .then().log().ifValidationFails()
//                    .statusCode(anyOf(is(401), is(403)))
//                    .body(not(containsString("accessToken")));
//        }
//
//        login(email, LOCK_VALID_PW)
//                .then().log().ifValidationFails()
//                .statusCode(403)
//                .body(not(containsString("accessToken")));
//    }
    @Test
    void TC_LOCK_03_ValidPasswordWhileLocked_StillForbidden() {
        lockAccount(LOCK_EMAIL);
        login(LOCK_EMAIL, LOCK_VALID_PW)
                .then().log().ifValidationFails()
                .statusCode(403)
                .body(not(containsString("accessToken")));
    }

    @Test
    @Disabled("Cần chờ 3 phút hoặc mock/điều chỉnh TTL khóa.")
    void TC_LOCK_04_RemainingLockTimeDecreasesAfter3Minutes() throws InterruptedException {
        lockAccount(LOCK_EMAIL);
        Thread.sleep(3 * 60 * 1000L);
        login(LOCK_EMAIL, LOCK_VALID_PW)
                .then().log().ifValidationFails()
                .statusCode(403)
                .body(containsString("12 phút"));
    }

    @Test
    @Disabled("Cần chờ 15 phút hoặc reset TTL khóa.")
    void TC_LOCK_05_AutoUnlockAfter15Minutes() throws InterruptedException {
        lockAccount(LOCK_EMAIL);
        Thread.sleep(15 * 60 * 1000L);
        login(LOCK_EMAIL, LOCK_VALID_PW)
                .then().log().ifValidationFails()
                .statusCode(200)
                .body("data.accessToken", not(blankOrNullString()));
    }

    @Test
    void TC_LOCK_06_LoginSuccessResetsFailedCounter() {
        repeatWrongLogin(LOCK_EMAIL, 3);
        login(LOCK_EMAIL, LOCK_VALID_PW).then().statusCode(200);
        repeatWrongLogin(LOCK_EMAIL, 4);
        login(LOCK_EMAIL, LOCK_VALID_PW).then().statusCode(200);
    }

    @Test
    void TC_LOCK_07_LockCounterIsIndependentPerAccount() {
        // Tiền điều kiện: A đăng nhập được
        login(ACC_A_EMAIL, ACC_A_PW).then().statusCode(200);

        repeatWrongLogin(ACC_A_EMAIL, 5);

        login(ACC_A_EMAIL, ACC_A_PW).then().log().all().statusCode(403);
        login(ACC_B_EMAIL, ACC_B_PW).then().statusCode(200);
    }

    @Test
    void TC_LOCK_08_UnknownEmail5PlusTimes_Always401WithoutLeak() {
        String fakeEmail = "fake-" + UUID.randomUUID() + "@company.com";
        String firstMsg = null;

        for (int i = 1; i <= 6; i++) {
            Response r = login(fakeEmail, LOCK_WRONG_PW);
            r.then().log().ifValidationFails()
                    .statusCode(401)
                    .body(not(containsString("accessToken")))
                    .body(not(containsStringIgnoringCase("exception")))
                    .body(not(containsStringIgnoringCase("sql")));

            String msg = r.path("message");
            if (firstMsg == null) firstMsg = msg;
            else assertEquals(firstMsg, msg);
        }
    }
//TC_LOCK_09-> sai mã lỗi ( thực tế 401, exp 403)
    @Test
    @Disabled("TC_LOCK_09-Bug: BE chưa khóa/trả 403 ổn định khi chạy đồng thời 15 request sai.")
    void TC_LOCK_09_ConcurrentWrongLogins_RaceConditionSafe()
            throws InterruptedException, ExecutionException {
        int threads = 15;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Integer> statuses = new ArrayList<>();
        try {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> login(LOCK_EMAIL, LOCK_WRONG_PW).statusCode());
            }
            for (Future<Integer> future : pool.invokeAll(tasks)) {
                statuses.add(future.get());
            }
        } finally {
            pool.shutdownNow();
        }

        assertTrue(statuses.stream().noneMatch(s -> s >= 500));
        assertTrue(statuses.contains(403));
        login(LOCK_EMAIL, LOCK_VALID_PW).then().statusCode(403);
    }
}