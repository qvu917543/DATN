package com.example.hr_ai_system.E2E.Login;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.hamcrest.Matcher;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("api")
class LoginApiTest {

    private static final String BASE_URL =
            System.getProperty("api.base", "http://localhost:7900");
    private static final String LOGIN_ENDPOINT = "/api/auth/login";

    private static final String VALID_EMAIL = "admin@gmail.com";
    private static final String VALID_PASSWORD = "123456";
    private static final String ERR_WRONG_LOGIN = "Email hoặc mật khẩu không đúng";

    private Response login(Object email, Object password) {
        Map<String, Object> body = new HashMap<>();
        if (email != null) body.put("email", email);
        if (password != null) body.put("password", password);
        return given().baseUri(BASE_URL).contentType(ContentType.JSON)
                .body(body)
                .when().post(LOGIN_ENDPOINT);
    }

    private static String jwtPayload(String token) {
        return new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]),
                StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private void assertFailedLogin(Response r, int... expectedStatuses) {
        List<Matcher<? super Integer>> matchers = new ArrayList<>();
        for (int status : expectedStatuses) {
            matchers.add(is(status));
        }
        Matcher<Integer> statusMatcher = expectedStatuses.length == 1
                ? is(expectedStatuses[0])
                : anyOf((Iterable) matchers);

        r.then().log().ifValidationFails()
                .statusCode(statusMatcher)
                .body(not(containsString("accessToken")));
    }

    @Test
    void TC_LOGIN_01_LoginSuccess() {
        login(VALID_EMAIL, VALID_PASSWORD)
                .then().log().ifValidationFails()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("errorCode", equalTo(1000))
                .body("data.accessToken", not(blankOrNullString()))
                .body("data.refreshToken", not(blankOrNullString()))
                .body("data.expiresIn", equalTo(28800))
                .body("data.mustChangePassword", equalTo(false));
    }

    @ParameterizedTest(name = "{0} -> expected {3}")
    @CsvSource({
            "TC-LOGIN-02, admin@gmail.com,      wrongpass,          401",
            "TC-LOGIN-03, notfound@company.com, password123,        401",
            "TC-LOGIN-06, '',                   '',                 401",
            "TC-LOGIN-07, abc@,                 password123,        401",
            "TC-LOGIN-12, inactive@company.com, password123,        403",
            "TC-LOGIN-14, ''' OR ''1''=''1',    ''' OR ''1''=''1', 401"
    })
    void loginNegativeCases_Template(String caseId, String email, String password, int expectedStatus) {
        Response r = login(email, password);
        assertFailedLogin(r, 400, 401, 403);

        if ("TC-LOGIN-02".equals(caseId) || "TC-LOGIN-03".equals(caseId)) {
            r.then().statusCode(expectedStatus)
                    .body(containsString(ERR_WRONG_LOGIN));
        }
    }

    @Test
    void TC_LOGIN_03_EmailNotFound_SameMessageAsWrongPassword() {
        Response notFound = login("notfound@company.com", "password123");
        Response wrongPw = login(VALID_EMAIL, "wrongpass");

        notFound.then().log().ifValidationFails()
                .statusCode(401)
                .body(containsString(ERR_WRONG_LOGIN));
        assertEquals((Object) wrongPw.path("message"), notFound.path("message"));
    }

    @Test
    void TC_LOGIN_04_MissingEmail() {
        login(null, "password123").then().log().ifValidationFails().statusCode(400);
    }

    @Test
    void TC_LOGIN_05_MissingPassword() {
        login(VALID_EMAIL, null).then().log().ifValidationFails().statusCode(400);
    }

    @Test
    void TC_LOGIN_08_EmailUpperCase() {
        login("ADMIN@Gmail.com", VALID_PASSWORD)
                .then().log().ifValidationFails()
                .statusCode(anyOf(is(200), is(401)));
    }

    @Test
    void TC_LOGIN_09_EmailWithLeadingTrailingSpaces() {
        login(" " + VALID_EMAIL + " ", VALID_PASSWORD)
                .then().log().ifValidationFails()
                .statusCode(anyOf(is(200), is(400), is(401)));
    }


    @Test
    void TC_LOGIN_10_LastLoginUpdated() throws Exception {

        String email = "quynhvt@gm-group.vn";
        String password = "Gm@123456";

        // 1. Lấy last_login trước khi đăng nhập
        Timestamp beforeLogin =
                DatabaseHelper.getLastLogin(email);

        System.out.println("Before login: " + beforeLogin);

        // 2. Ghi nhận thời điểm bắt đầu request
        Timestamp loginStart =
                new Timestamp(System.currentTimeMillis());

        // 3. Thực hiện login
        Response response = login(email, password);

        System.out.println("HTTP Status: " + response.statusCode());
        System.out.println("Response Body: "
                + response.asPrettyString());

        // 4. Kiểm tra đăng nhập thành công
        assertEquals(200, response.statusCode(),
                "Login API failed!");

        assertTrue(
                response.jsonPath().getBoolean("success"),
                "Login was not successful!"
        );

        // 5. Chờ Backend cập nhật Database
        Timestamp afterLogin = null;

        for (int i = 0; i < 20; i++) {

            Thread.sleep(500);

            afterLogin = DatabaseHelper.getLastLogin(email);

            if (afterLogin != null &&
                    !afterLogin.before(loginStart)) {
                break;
            }
        }

        System.out.println("After login: " + afterLogin);

        // 6. Kiểm tra last_login không NULL
        assertNotNull(
                afterLogin,
                "FAIL: last_login is still NULL"
        );

        // 7. Kiểm tra last_login được cập nhật sau khi bắt đầu login
        assertFalse(
                afterLogin.before(loginStart),
                "FAIL: last_login was not updated after login!"
        );

        // 8. Kiểm tra giá trị đã thay đổi so với trước login
        if (beforeLogin != null) {
            assertTrue(
                    afterLogin.after(beforeLogin),
                    "FAIL: last_login was not updated!"
            );
        }

        System.out.println("TC_LOGIN_10 PASSED");
    }

    void TC_LOGIN_11_LoginByRole(String email, String password, String expectedRole) {
        String token = login(email, password)
                .then().log().ifValidationFails()
                .statusCode(200)
                .extract().path("data.accessToken");

        String payload = jwtPayload(token).toUpperCase();
        assertTrue(payload.contains(expectedRole),
                "JWT không chứa role " + expectedRole + ": " + payload);
    }

    @Test
    void TC_LOGIN_13_MalformedJson() {
        given().baseUri(BASE_URL).contentType(ContentType.JSON)
                .body("{\"email\": \"admin@gmail.com\", \"password\": ")
                .when().post(LOGIN_ENDPOINT)
                .then().log().ifValidationFails()
                .statusCode(400);
    }

    @Test
    void TC_LOGIN_15_VeryLongPassword() {
        Response r = login(VALID_EMAIL, "a".repeat(5000));
        r.then().log().ifValidationFails()
                .statusCode(anyOf(is(400), is(401), is(413)));
        assertTrue(r.time() < 5000, "Server phản hồi quá chậm: " + r.time() + " ms");
    }
}