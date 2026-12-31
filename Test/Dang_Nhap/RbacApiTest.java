package com.example.hr_ai_system.E2E.Login;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.example.hr_ai_system.E2E.Login.ApiSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tài khoản role: -Dtest.<role>.email / -Dtest.<role>.password (role = admin|hr|manager|employee)
 * Dữ liệu: -Dtest.team.emp.id=<id NV thuộc team của manager>  -Dtest.outside.emp.id=<id NV ngoài team>
 * Các endpoint chưa có trong tài liệu có thể override bằng -D (xem hằng số bên dưới).
 */
@Tag("api")
class RbacApiTest {

    private static final String SALARY_PATH = prop("api.salary", "/api/payroll/employee/{id}");
    private static final String LEAVE_APPROVE_PATH = prop("api.leave.approve", "/api/leaves/{id}/approve");
    private static final String CV_UPLOAD_PATH = prop("api.cv.upload", "/api/cv/upload");
    private static final String CHATBOT_PATH = prop("api.chatbot", "/api/chatbot/chat");
    private static final String PERFORMANCE_PATH = prop("api.performance", "/api/performance");

    // ===== Helpers =====
    private static String teamEmpId() {
        String id = prop("test.team.emp.id", "");
        Assumptions.assumeFalse(id.isBlank(), "Cần -Dtest.team.emp.id=<id nhân viên thuộc team của MANAGER>");
        return id;
    }

    private static String outsideEmpId() {
        String id = prop("test.outside.emp.id", "");
        Assumptions.assumeFalse(id.isBlank(), "Cần -Dtest.outside.emp.id=<id nhân viên ngoài team>");
        return id;
    }

    private static String myId(String role) {
        return String.valueOf((Object) request("GET", ME, headerOf(role), null).path("data.id"));
    }

    private static Map<String, Object> newEmployeeBody() {
        String u = UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> m = new HashMap<>();
        m.put("fullName", "Auto Test " + u);
        m.put("email", "auto." + u + "@example.com");
        m.put("phone", "09" + (10000000 + (int) (Math.random() * 89999999)));
        // Bổ sung các field bắt buộc khác của EmployeeRequest nếu có (department, position, ...)
        return m;
    }

    private static String createEmployeeAsAdmin() {
        Response res = request("POST", "/api/employees", headerOf("ADMIN"), newEmployeeBody());
        assertEquals(201, res.statusCode(), "Không tạo được employee tạm: " + res.asString());
        return String.valueOf((Object) res.path("data.id"));
    }

    // ===== Tests =====
    @Test
    void TC_RBAC_01_AdminEndpointAccess() {
        expectRoles(h -> request("GET", "/api/admin/users", h, null),
                "ADMIN=200,HR=403,MANAGER=403,EMPLOYEE=403,NONE=401");
    }

    @Test
    void TC_RBAC_02_DeleteEmployee() {
        String id = createEmployeeAsAdmin();
        // Các role không đủ quyền chạy trước, ADMIN chạy cuối cùng để xoá thật
        expectRoles(h -> request("DELETE", "/api/employees/" + id, h, null),
                "HR=403,MANAGER=403,EMPLOYEE=403,NONE=401");
        expectRoles(h -> request("DELETE", "/api/employees/" + id, h, null), "ADMIN=200|204");
    }

    @Test
    void TC_RBAC_03_CreateEmployee() {
        Map<String, String> created = new HashMap<>();
        expectRoles(h -> {
            Response res = request("POST", "/api/employees", h, newEmployeeBody());
            if (res.statusCode() == 201) created.put(UUID.randomUUID().toString(), String.valueOf((Object) res.path("data.id")));
            return res;
        }, "ADMIN=201,HR=201,MANAGER=403,EMPLOYEE=403,NONE=401");
        // Dọn dữ liệu rác
        created.values().forEach(id -> request("DELETE", "/api/employees/" + id, headerOf("ADMIN"), null));
    }

    @Test
    void TC_RBAC_04_ListEmployees() {
        expectRoles(h -> request("GET", "/api/employees", h, null),
                "ADMIN=200,HR=200,MANAGER=200,EMPLOYEE=403,NONE=401");

        // MANAGER chỉ thấy nhân viên trong team
        String outside = prop("test.outside.emp.id", "");
        if (!outside.isBlank()) {
            String body = request("GET", "/api/employees", headerOf("MANAGER"), null).asString();
            assertFalse(body.contains("\"id\":" + outside) || body.contains("\"id\": " + outside),
                    "MANAGER không được thấy nhân viên ngoài team");
        }
    }

    @Test
    void TC_RBAC_05_GetOtherEmployee() {
        String teamId = teamEmpId();
        expectRoles(h -> request("GET", "/api/employees/" + teamId, h, null),
                "ADMIN=200,HR=200,MANAGER=200,EMPLOYEE=403,NONE=401");
        String outsideId = outsideEmpId();
        expectRoles(h -> request("GET", "/api/employees/" + outsideId, h, null),
                "ADMIN=200,HR=200,MANAGER=403,EMPLOYEE=403,NONE=401");
    }

    @Test
    void TC_RBAC_06_GetOwnProfile() {
        for (String role : new String[]{"ADMIN", "HR", "MANAGER", "EMPLOYEE"}) {
            String id = myId(role);
            assertEquals(200, request("GET", "/api/employees/" + id, headerOf(role), null).statusCode(),
                    role + " phải xem được hồ sơ của chính mình");
        }
        expectRoles(h -> request("GET", "/api/employees/1", h, null), "NONE=401");
    }

    @Test
    void TC_RBAC_07_ViewOtherEmployeeSalary() {
        String teamPath = SALARY_PATH.replace("{id}", teamEmpId());
        expectRoles(h -> request("GET", teamPath, h, null),
                "ADMIN=200,HR=200,MANAGER=200,EMPLOYEE=403,NONE=401");
        String outPath = SALARY_PATH.replace("{id}", outsideEmpId());
        expectRoles(h -> request("GET", outPath, h, null),
                "ADMIN=200,HR=200,MANAGER=403,EMPLOYEE=403,NONE=401");
    }

    @Test
    void TC_RBAC_08_ApproveOtherEmployeeLeave() {
        // Cần -Dtest.team.leave.id / -Dtest.outside.leave.id (đơn nghỉ phép PENDING; mỗi lần chạy dùng đơn mới nếu role được duyệt)
        String teamLeave = prop("test.team.leave.id", "");
        String outsideLeave = prop("test.outside.leave.id", "");
        Assumptions.assumeFalse(teamLeave.isBlank() || outsideLeave.isBlank(),
                "Cần -Dtest.team.leave.id và -Dtest.outside.leave.id");
        // Các role bị từ chối chạy trước
        expectRoles(h -> request("PUT", LEAVE_APPROVE_PATH.replace("{id}", teamLeave), h, null),
                "EMPLOYEE=403,NONE=401");
        expectRoles(h -> request("PUT", LEAVE_APPROVE_PATH.replace("{id}", outsideLeave), h, null),
                "MANAGER=403,EMPLOYEE=403,NONE=401");
        // Role được duyệt (có thể đổi trạng thái đơn => dùng dữ liệu test)
        expectRoles(h -> request("PUT", LEAVE_APPROVE_PATH.replace("{id}", teamLeave), h, null), "MANAGER=200");
    }

    @Test
    void TC_RBAC_09_UploadCv() throws Exception {
        File cv = File.createTempFile("cv-test", ".pdf");
        Files.write(cv.toPath(), "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8));
        cv.deleteOnExit();
        expectRoles(h -> {
            var req = RestAssured.given().baseUri(BASE_URL).multiPart("file", cv, "application/pdf");
            if (h != null) req.header("Authorization", h);
            return req.when().post(CV_UPLOAD_PATH);
        }, "ADMIN=200,HR=200,MANAGER=403,EMPLOYEE=403,NONE=401");
    }

    @Test
    void TC_RBAC_10_UseChatbot() {
        expectRoles(h -> request("POST", CHATBOT_PATH, h, Map.of("message", "Xin chào")),
                "ADMIN=200,HR=200,MANAGER=200,EMPLOYEE=200,NONE=401");
    }

    @Test
    void TC_RBAC_11_ViewPerformance() {
        expectRoles(h -> request("GET", PERFORMANCE_PATH, h, null),
                "ADMIN=200,HR=200,MANAGER=200,EMPLOYEE=200,NONE=401");
        // Phạm vi dữ liệu (toàn bộ / team / bản thân) cần so sánh số lượng bản ghi theo dữ liệu seed:
        int admin = request("GET", PERFORMANCE_PATH, headerOf("ADMIN"), null).jsonPath().getList("data").size();
        int manager = request("GET", PERFORMANCE_PATH, headerOf("MANAGER"), null).jsonPath().getList("data").size();
        int employee = request("GET", PERFORMANCE_PATH, headerOf("EMPLOYEE"), null).jsonPath().getList("data").size();
        assertTrue(admin >= manager, "Báo cáo ADMIN phải >= báo cáo Team");
        assertTrue(manager >= employee, "Báo cáo Team phải >= báo cáo bản thân");
    }

    @Test
    void TC_RBAC_12_IdorOnEmployeeRole() {
        String other = outsideEmpId();
        Response res = request("GET", "/api/employees/" + other, headerOf("EMPLOYEE"), null);
        assertEquals(403, res.statusCode());
        assertFalse(res.asString().toLowerCase().contains("email"), "Không được trả dữ liệu nhân viên khác");
    }

    @Test
    void TC_RBAC_13_ManagerAccessOutsideTeam() {
        String other = outsideEmpId();
        assertEquals(403, request("GET", "/api/employees/" + other, headerOf("MANAGER"), null).statusCode());
        assertEquals(403, request("GET", SALARY_PATH.replace("{id}", other), headerOf("MANAGER"), null).statusCode());
    }

    @Test
    void TC_RBAC_14_TamperedRoleClaimInJwt() {
        String token = tokenOf("EMPLOYEE");
        String payload = decodePart(token, 1);
        String forgedPayload = payload.replaceAll("EMPLOYEE", "ADMIN");
        assertNotEquals(payload, forgedPayload, "Payload không chứa claim role=EMPLOYEE, hãy chỉnh lại regex");
        // Giữ nguyên header + signature cũ
        String[] parts = token.split("\\.");
        String forged = parts[0] + "." + b64Url(forgedPayload.getBytes(StandardCharsets.UTF_8)) + "." + parts[2];
        assertEquals(401, request("GET", "/api/admin/users", bearer(forged), null).statusCode());
    }

    @Test
    void TC_RBAC_15_PrivilegeEscalationViaRoleParameter() {
        String email = prop("test.employee.email", "employee@gmail.com");
        String pwd = prop("test.employee.password", "123456");
        Response res = spec(null)
                .body(Map.of("email", email, "password", pwd, "role", "ADMIN", "roles", new String[]{"ADMIN"}))
                .when().post(LOGIN);
        assertTrue(res.statusCode() == 200 || res.statusCode() == 400, "Nhận " + res.statusCode());
        if (res.statusCode() == 200) {
            String token = accessTokenOf(res);
            assertEquals(403, request("GET", "/api/admin/users", bearer(token), null).statusCode(),
                    "Tham số role từ client phải bị bỏ qua");
            String role = request("GET", ME, bearer(token), null).path("data.role");
            assertFalse(String.valueOf(role).toUpperCase().contains("ADMIN"));
        }
    }

    @Test
    @Disabled("Cần Admin hạ quyền User A trong DB/API rồi dùng token cũ gọi API MANAGER. Kết quả tuỳ thiết kế (check DB mỗi request => 403).")
    void TC_RBAC_16_TokenAfterRoleChanged() {}

    @Test
    void TC_RBAC_17_BackendBlocksWhatUiHides() {
        // Phần UI "ẩn nút Tạo nhân viên" kiểm tra ở UiLoginTest; ở đây kiểm tra Backend chặn gọi trực tiếp
        request("POST", "/api/employees", headerOf("EMPLOYEE"), newEmployeeBody()).then().statusCode(403);
    }
}