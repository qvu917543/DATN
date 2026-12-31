package com.example.hr_ai_system.E2E.Login;

import com.microsoft.playwright.*;
import org.junit.jupiter.api.*;

import java.net.HttpURLConnection;
import java.net.URL;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Test UI bằng Playwright for Java.
 * Chạy: -Dui.base=http://localhost:5173 -Dui.headless=false
 * Lần đầu: Playwright tự tải trình duyệt (cần internet).
 * Locator tổng quát vì LoginForm.jsx chưa có; dùng codegen để lấy locator chính xác nếu cần.
 */
@Tag("ui")
class UiLoginTest {

    private static final String UI_BASE = System.getProperty("ui.base", "http://localhost:5173");
    private static final String LOGIN_URL = UI_BASE + "/login";

    private static Playwright playwright;
    private static Browser browser;
    private BrowserContext context; // mỗi test 1 context => storage/cookie tách biệt
    private Page page;

    // ===== Locators =====
    private Locator email()    { return page.locator("form input:not([type='password']):not([type='checkbox']):not([type='hidden'])").first(); }
    private Locator password() { return page.locator("form input[type='password']"); }
    private Locator submit()   { return page.locator("form button[type='submit']"); }
    private Locator error()    { return page.locator("[role='alert'], .Toastify__toast, [class*='text-red'], [class*='bg-red']").first(); }
    private Locator logout()   { return page.getByText(java.util.regex.Pattern.compile("Đăng xuất|Logout|Sign out", java.util.regex.Pattern.CASE_INSENSITIVE)).first(); }

    @BeforeAll
    static void startBrowser() {
        boolean up;
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(LOGIN_URL).openConnection();
            c.setConnectTimeout(3000);
            up = c.getResponseCode() < 500;
        } catch (Exception e) {
            up = false;
        }
        Assumptions.assumeTrue(up, "Frontend không chạy tại " + UI_BASE + " (dùng -Dui.base=...)");
        playwright = Playwright.create();
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setHeadless(Boolean.parseBoolean(System.getProperty("ui.headless", "true"))));
    }

    @AfterAll
    static void stopBrowser() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    @BeforeEach
    void openLoginPage() {
        context = browser.newContext(new Browser.NewContextOptions().setViewportSize(1366, 900));
        page = context.newPage();
        page.setDefaultTimeout(10_000);
        page.navigate(LOGIN_URL);
    }

    @AfterEach
    void closeContext() {
        if (context != null) context.close();
    }

    // ===== Helpers =====
    private static String account(String role, String field, String def) {
        return System.getProperty("test." + role + "." + field, def);
    }

    private void fillAndSubmit(String mail, String pwd) {
        email().fill(mail);
        password().fill(pwd);
        submit().click();
    }

    private void loginAs(String role) {
        fillAndSubmit(account(role, "email", role + "@gmail.com"), account(role, "password", "123456"));
        page.waitForURL(url -> !url.contains("/login"));
    }

    private void switchToVietnamese() {
        try {
            page.locator("div.group.relative > button").hover();
            page.getByText(java.util.regex.Pattern.compile("Tiếng Việt|Vietnamese|Việt")).first()
                    .click(new Locator.ClickOptions().setTimeout(2000));
        } catch (Exception ignored) {
            // giữ ngôn ngữ mặc định
        }
    }

    // ===== Tests =====
    @Test
    void TC_UI_01_RedirectAfterSuccessfulLogin() {
        loginAs("admin");
        assertFalse(page.url().contains("/login"), "URL: " + page.url());
        String home = System.getProperty("ui.admin.home", "");
        if (!home.isBlank()) assertTrue(page.url().contains(home), "URL: " + page.url());
    }

    @Test
    void TC_UI_02_ErrorMessageDisplayed() {
        switchToVietnamese();
        fillAndSubmit("admin@gmail.com", "sai-mat-khau-xyz");
        assertThat(error()).isVisible();
        assertThat(error()).containsText(System.getProperty("ui.error.text", "Sai email hoặc mật khẩu"));
        assertTrue(page.url().contains("/login"));
    }

    @Test
    void TC_UI_03_ExpiredTokenHandledGracefully() {
        loginAs("admin");
        page.evaluate("() => { for (const s of [localStorage, sessionStorage]) for (const k of Object.keys(s)) {"
                + " if (/token/i.test(k)) s.setItem(k, 'expired.invalid.token');"
                + " else { const v = s.getItem(k) || '';"
                + " s.setItem(k, v.replace(/(\"(accessToken|token)\"\\s*:\\s*\")[^\"]+/g, '$1expired.invalid.token')); } } }");
        page.reload();
        page.waitForLoadState();
        // Về /login hoặc tự refresh token đều chấp nhận, giao diện không được trắng
        assertThat(page.locator("#root *").first()).isVisible();
    }

    @Test
    void TC_UI_04_LogoutClearsSessionAndBackButton() {
        loginAs("admin");
        String protectedUrl = page.url();
        String menu = System.getProperty("ui.user.menu", ""); // selector menu avatar nếu nút Đăng xuất nằm trong menu
        if (!menu.isBlank()) page.locator(menu).click();
        logout().click();
        page.waitForURL(url -> url.contains("/login"));

        Object leftovers = page.evaluate("() => [localStorage, sessionStorage].flatMap(s => Object.keys(s)"
                + ".filter(k => /token/i.test(k) || /accessToken|refreshToken/.test(s.getItem(k) || ''))).length");
        assertEquals(0, ((Number) leftovers).intValue(), "Storage vẫn còn token sau logout");

        page.goBack();
        page.waitForLoadState();
        assertTrue(page.url().contains("/login") || !page.url().equals(protectedUrl),
                "Bấm Back vẫn xem được trang cũ: " + page.url());
    }

    @Test
    void TC_UI_05_DirectAccessToForbiddenUrl() {
        loginAs("employee");
        String forbidden = System.getProperty("ui.admin.url", "/admin/dashboard");
        page.navigate(UI_BASE + forbidden);
        page.waitForLoadState();
        page.waitForTimeout(1500); // chờ SPA redirect
        String body = page.locator("body").innerText().toLowerCase();
        assertTrue(page.url().contains("403") || !page.url().contains(forbidden)
                        || body.contains("403") || body.contains("forbidden") || body.contains("không có quyền"),
                "EMPLOYEE không được vào trang admin, URL=" + page.url());
    }

    @Test
    void TC_UI_05b_CreateEmployeeButtonHiddenForEmployee() {
        loginAs("employee");
        page.navigate(UI_BASE + System.getProperty("ui.employees.url", "/employees"));
        page.waitForLoadState();
        assertThat(page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(java.util.regex.Pattern.compile("Tạo nhân viên|Thêm nhân viên|Add Employee|Create Employee"))))
                .hasCount(0);
    }

    @Test
    void TC_UI_06a_PasswordToggle() {
        password().fill("secret123");
        ElementHandle input = password().elementHandle(); // handle giữ nguyên dù type đổi password <-> text
        assertEquals("password", input.getAttribute("type"));

        Locator toggle = password().locator("xpath=ancestor::div[1]").locator("button:not([type='submit'])");
        assertTrue(toggle.count() > 0, "Không tìm thấy nút ẩn/hiện mật khẩu (chỉnh locator theo LoginForm.jsx)");
        toggle.first().click();
        assertEquals("text", input.getAttribute("type"));
        toggle.first().click();
        assertEquals("password", input.getAttribute("type"));
    }

    @Test
    void TC_UI_06b_EnterKeySubmitsForm() {
        email().fill(account("admin", "email", "admin@gmail.com"));
        password().fill(account("admin", "password", "123456"));
        password().press("Enter");
        page.waitForURL(url -> !url.contains("/login"));
    }

    @Test
    void TC_UI_06c_SubmitButtonDisabledWhileProcessing() {
        // Làm chậm response login 1.5s để chắc chắn quan sát được trạng thái "đang xử lý"
        page.route("**/api/auth/login", route -> {
            try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
            route.fulfill(new Route.FulfillOptions().setStatus(401)
                    .setContentType("application/json").setBody("{\"success\":false,\"message\":\"x\"}"));
        });
        email().fill("admin@gmail.com");
        password().fill("sai-mat-khau");
        submit().click();
        assertThat(submit()).isDisabled();
    }
}