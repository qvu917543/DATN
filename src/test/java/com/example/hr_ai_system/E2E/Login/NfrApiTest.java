package com.example.hr_ai_system.E2E.Login;

import io.restassured.response.Response;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * TC-NFR-02 cần lệnh restart server: -Dtest.restart.cmd="docker restart hr-backend"
 * (kèm -Dtest.restart.wait.seconds=30 nếu server khởi động chậm)
 */
@Tag("api")
class NfrApiTest {

    private static final String EMAIL = prop("test.admin.email", "admin@gmail.com");
    private static final String PASSWORD = prop("test.admin.password", "123456");

    @Test
    void TC_NFR_01_LoginPerformanceWithBCrypt12() {
        // Warm-up (JIT, connection pool)
        for (int i = 0; i < 3; i++) login(EMAIL, PASSWORD);

        int runs = 10;
        long total = 0;
        for (int i = 0; i < runs; i++) {
            Response r = login(EMAIL, PASSWORD);
            assertEquals(200, r.statusCode());
            total += r.time();
        }
        long avg = total / runs;
        System.out.println("Login avg response time = " + avg + " ms");

        // Mục tiêu ~200-500ms. Cận dưới thấp (>= 50ms) để phát hiện nếu strength bị giảm bất thường.
        long max = Long.parseLong(prop("nfr.login.max.ms", "1000")); // nới trần cho môi trường CI
        assertTrue(avg <= max, "Login quá chậm: " + avg + "ms > " + max + "ms");
        assertTrue(avg >= 50, "Login quá nhanh (" + avg + "ms) - kiểm tra lại BCrypt strength");
    }

    @Test
    void TC_NFR_02_RegressionErr001_JwtValidAfterServerRestart() throws Exception {
        String cmd = prop("test.restart.cmd", "");
        Assumptions.assumeFalse(cmd.isBlank(), "Cần -Dtest.restart.cmd=\"<lệnh restart server>\"");

        Response login = loginOk(EMAIL, PASSWORD);
        String access = accessTokenOf(login);
        String refresh = refreshTokenOf(login);

        Process p = new ProcessBuilder("bash", "-c", cmd).inheritIO().start();
        assertTrue(p.waitFor(120, TimeUnit.SECONDS), "Lệnh restart chạy quá lâu");
        assertEquals(0, p.exitValue(), "Lệnh restart thất bại");

        // Chờ server sẵn sàng
        long deadline = System.currentTimeMillis() + Long.parseLong(prop("test.restart.wait.seconds", "60")) * 1000;
        boolean up = false;
        while (System.currentTimeMillis() < deadline && !up) {
            try {
                up = request("GET", ME, bearer(access), null).statusCode() != 0;
            } catch (Exception e) {
                Thread.sleep(2000);
            }
        }
        assertTrue(up, "Server không khởi động lại kịp");

        // Token stateless: JWT secret ổn định (từ env) => token cũ vẫn dùng được
        request("GET", ME, bearer(access), null).then().statusCode(200);
        refresh(refresh).then().statusCode(200);
    }
}