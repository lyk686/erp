package com.chengchuan.erp;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;

@SpringBootTest
@AutoConfigureMockMvc
class ErpIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    TestDatabase db;
    @Autowired PasswordEncoder passwords;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        TestDatabase.configure(registry);
    }

    @AfterAll
    static void cleanupDatabase() throws Exception {
        TestDatabase.dispose();
    }

    long warehouse, target, supplier, customer, shop, channel, product, second;
    String suffix;

    @BeforeEach
    void fixture() throws Exception {
        db = new TestDatabase(jdbc);
        if (db.count("SELECT COUNT(*) FROM app_user WHERE username='admin'") == 0)
            db.insert(
                    "INSERT INTO app_user(username,display_name,password_hash,role)"
                        + " VALUES('admin','测试管理员',?,'ADMIN')",
                    passwords.encode("Erp@123456"));
        suffix = UUID.randomUUID().toString().substring(0, 8);
        if (db.count("SELECT COUNT(*) FROM master_data WHERE kind='CATEGORY' AND name='测试分类'") == 0)
            master("CATEGORY", "TESTCAT", "测试分类");
        if (db.count("SELECT COUNT(*) FROM master_data WHERE kind='UNIT' AND name='件'") == 0)
            master("UNIT", "TESTUNIT", "件");
        if (db.count("SELECT COUNT(*) FROM app_user WHERE username='concurrent'") == 0)
            db.insert(
                    "INSERT INTO app_user(username,display_name,password_hash,role)"
                        + " VALUES('concurrent','并发用户',?,'ADMIN')",
                    passwords.encode("Test@12345"));
        warehouse = master("WAREHOUSE", "W" + suffix, "测试仓" + suffix);
        target = master("WAREHOUSE", "T" + suffix, "目标仓" + suffix);
        supplier = master("SUPPLIER", "S" + suffix, "供应商" + suffix);
        customer = master("CUSTOMER", "C" + suffix, "客户" + suffix);
        shop = master("SHOP", "H" + suffix, "店铺" + suffix);
        channel = master("CHANNEL", "L" + suffix, "物流" + suffix);
        product = createProduct("P" + suffix);
        second = createProduct("Q" + suffix);
    }

    long master(String kind, String code, String name) throws Exception {
        return id(write("/masters", Map.of("kind", kind, "code", code, "name", name), 200));
    }

    long createProduct(String code) throws Exception {
        return id(
                write(
                        "/products",
                        Map.of(
                                "code",
                                code,
                                "name",
                                code,
                                "category",
                                "测试分类",
                                "unit",
                                "件",
                                "purchase_price",
                                10,
                                "sale_price",
                                20,
                                "safety_stock",
                                2),
                        200));
    }

    Map<String, Object> line(long p, int qty, int price) {
        return Map.of("product_id", p, "qty", qty, "price", price);
    }

    long order(int qty) throws Exception {
        return id(
                write(
                        "/orders",
                        Map.of(
                                "customer_id",
                                customer,
                                "shop_id",
                                shop,
                                "warehouse_id",
                                warehouse,
                                "external_no",
                                UUID.randomUUID().toString(),
                                "address",
                                "测试地址",
                                "lines",
                                List.of(line(product, qty, 20))),
                        200));
    }

    long purchase(int qty) throws Exception {
        return id(
                write(
                        "/purchases",
                        Map.of(
                                "supplier_id",
                                supplier,
                                "warehouse_id",
                                warehouse,
                                "lines",
                                List.of(line(product, qty, 10))),
                        200));
    }

    void stock(int qty) throws Exception {
        write(
                "/inventory/count",
                Map.of(
                        "warehouse_id",
                        warehouse,
                        "product_id",
                        product,
                        "qty",
                        qty,
                        "reason",
                        "测试期初库存"),
                200);
    }

    Map<String, Object> balance() {
        return db.one(
                "SELECT * FROM inventory WHERE warehouse_id=? AND product_id=?",
                warehouse,
                product);
    }

    long purchaseLine(long p) {
        return TestDatabase.n(db.one("SELECT * FROM purchase_line WHERE purchase_id=?", p), "id");
    }

    void receive(long p, int qty) throws Exception {
        write(
                "/purchases/" + p + "/receive",
                Map.of("lines", List.of(Map.of("line_id", purchaseLine(p), "qty", qty))),
                200);
    }

    long shipment(long o) {
        return TestDatabase.n(db.one("SELECT * FROM shipment WHERE order_id=?", o), "id");
    }

    void ship(long o) throws Exception {
        write("/orders/" + o + "/approve", Map.of(), 200);
        long s = shipment(o);
        write("/shipments/" + s + "/pick", Map.of(), 200);
        write(
                "/shipments/" + s + "/ship",
                Map.of("channel_id", channel, "tracking_no", UUID.randomUUID().toString()),
                200);
    }

    long salesLine(long o) {
        return TestDatabase.n(db.one("SELECT id FROM sales_line WHERE order_id=?", o), "id");
    }

    long requestReturn(long o, int qty) throws Exception {
        return id(
                write(
                        "/returns",
                        Map.of(
                                "order_id",
                                o,
                                "reason",
                                "测试退货",
                                "lines",
                                List.of(Map.of("line_id", salesLine(o), "qty", qty))),
                        200));
    }

    void inspect(long r, int good, int damaged) throws Exception {
        write("/returns/" + r + "/approve", Map.of(), 200);
        long line =
                TestDatabase.n(db.one("SELECT id FROM after_sale_line WHERE return_id=?", r), "id");
        write(
                "/returns/" + r + "/receive",
                Map.of(
                        "lines",
                        List.of(Map.of("line_id", line, "good_qty", good, "damaged_qty", damaged))),
                200);
    }

    long settlement(String kind, long root) {
        return TestDatabase.n(
                db.one(
                        "SELECT id FROM settlement WHERE kind=? AND root_id=? ORDER BY id DESC",
                        kind,
                        root),
                "id");
    }

    Map<String, Object> write(String path, Map<String, Object> b, int expected) throws Exception {
        return write(path, b, expected, UUID.randomUUID().toString());
    }

    Map<String, Object> write(String path, Map<String, Object> b, int expected, String key)
            throws Exception {
        var r = request(path, b, key, "admin", "ADMIN");
        assertEquals(expected, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return map(r);
    }

    MvcResult request(String path, Map<String, Object> b, String key, String username, String role)
            throws Exception {
        if (path.equals("/masters") || path.equals("/products")) {
            b = new HashMap<>(b);
            b.putIfAbsent("active", true);
        }
        return mvc.perform(
                        post("/api" + path)
                                .with(user(username).roles(role))
                                .with(csrf())
                                .header("Idempotency-Key", key)
                                .contentType("application/json")
                                .content(json.writeValueAsString(b)))
                .andReturn();
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> map(MvcResult r) throws Exception {
        return json.readValue(r.getResponse().getContentAsString(), Map.class);
    }

    long id(Map<String, Object> m) {
        return ((Number) m.get("id")).longValue();
    }

    @Test
    void catalogValidationAndMapping() throws Exception {
        assertEquals(0, TestDatabase.n(balance(), "on_hand"));
        assertEquals(
                2,
                db.count("SELECT COUNT(*) FROM inventory WHERE product_id=?", product)
                        - db.count(
                                "SELECT COUNT(*) FROM inventory WHERE product_id=? AND warehouse_id"
                                    + " NOT IN (?,?)",
                                product,
                                warehouse,
                                target));
        write(
                "/mappings",
                Map.of("shop_id", shop, "external_sku", "EXT", "product_id", product),
                200);
        write(
                "/mappings",
                Map.of("shop_id", shop, "external_sku", "EXT", "product_id", second),
                409);
        write(
                "/products",
                Map.of(
                        "code",
                        "BAD" + suffix,
                        "name",
                        "错误",
                        "category",
                        "测试分类",
                        "unit",
                        "件",
                        "purchase_price",
                        -1,
                        "sale_price",
                        10,
                        "safety_stock",
                        0),
                400);
    }

    @Test
    void purchasingPartialReceiptCreatesExactPayables() throws Exception {
        long p = purchase(10);
        write("/purchases/" + p + "/approve", Map.of(), 200);
        receive(p, 4);
        assertEquals(
                "PARTIAL", db.one("SELECT status FROM purchase_order WHERE id=?", p).get("status"));
        receive(p, 6);
        assertEquals(10, TestDatabase.n(balance(), "on_hand"));
        assertEquals(
                "RECEIVED",
                db.one("SELECT status FROM purchase_order WHERE id=?", p).get("status"));
        assertEquals(
                new BigDecimal("100.00"),
                db.sum(
                        "SELECT SUM(amount) FROM settlement WHERE root_type='PURCHASE' AND"
                            + " root_id=?",
                        p));
        assertEquals(2, db.count("SELECT COUNT(*) FROM goods_receipt WHERE purchase_id=?", p));
    }

    @Test
    void overReceiptAndCancellingReceivedPurchaseRejected() throws Exception {
        long p = purchase(3);
        write("/purchases/" + p + "/approve", Map.of(), 200);
        write(
                "/purchases/" + p + "/receive",
                Map.of("lines", List.of(Map.of("line_id", purchaseLine(p), "qty", 4))),
                409);
        assertEquals(0, TestDatabase.n(balance(), "on_hand"));
        receive(p, 1);
        write("/purchases/" + p + "/cancel", Map.of(), 409);
    }

    @Test
    void orderReservationIdempotencyAndCancel() throws Exception {
        stock(10);
        long o = order(3);
        String key = UUID.randomUUID().toString();
        write("/orders/" + o + "/approve", Map.of(), 200, key);
        write("/orders/" + o + "/approve", Map.of(), 200, key);
        assertEquals(10, TestDatabase.n(balance(), "on_hand"));
        assertEquals(3, TestDatabase.n(balance(), "reserved"));
        assertEquals(1, db.count("SELECT COUNT(*) FROM shipment WHERE order_id=?", o));
        write("/orders/" + o + "/cancel", Map.of(), 200);
        assertEquals(0, TestDatabase.n(balance(), "reserved"));
        write("/orders/" + o + "/cancel", Map.of("unexpected", true), 409, key);
    }

    @Test
    void multiLineShortageRollsBackEarlierReservation() throws Exception {
        stock(10);
        long o =
                id(
                        write(
                                "/orders",
                                Map.of(
                                        "customer_id",
                                        customer,
                                        "shop_id",
                                        shop,
                                        "warehouse_id",
                                        warehouse,
                                        "external_no",
                                        suffix,
                                        "address",
                                        "测试",
                                        "lines",
                                        List.of(line(product, 2, 20), line(second, 1, 20))),
                                200));
        write("/orders/" + o + "/approve", Map.of(), 409);
        assertEquals(0, TestDatabase.n(balance(), "reserved"));
        assertEquals(
                "PENDING", db.one("SELECT status FROM sales_order WHERE id=?", o).get("status"));
        assertEquals(0, db.count("SELECT COUNT(*) FROM shipment WHERE order_id=?", o));
    }

    @Test
    void fulfilmentDeductionsReceivableAndTracking() throws Exception {
        stock(10);
        long o = order(3);
        ship(o);
        assertEquals(7, TestDatabase.n(balance(), "on_hand"));
        assertEquals(0, TestDatabase.n(balance(), "reserved"));
        long s = shipment(o);
        write(
                "/shipments/" + s + "/ship",
                Map.of("channel_id", channel, "tracking_no", "DUP"),
                409);
        write("/orders/" + o + "/cancel", Map.of(), 409);
        assertEquals(
                1,
                db.count(
                        "SELECT COUNT(*) FROM settlement WHERE kind='RECEIVABLE' AND root_id=?",
                        o));
        write(
                "/shipments/" + s + "/track",
                Map.of("status", "DELIVERED", "description", "跳过运输"),
                409);
        write(
                "/shipments/" + s + "/track",
                Map.of("status", "IN_TRANSIT", "description", "运输中"),
                200);
        write(
                "/shipments/" + s + "/track",
                Map.of("status", "DELIVERED", "description", "签收"),
                200);
        assertEquals(
                "COMPLETED", db.one("SELECT status FROM sales_order WHERE id=?", o).get("status"));
    }

    @Test
    void shippingRequiresPicking() throws Exception {
        stock(10);
        long o = order(1);
        write("/orders/" + o + "/approve", Map.of(), 200);
        write(
                "/shipments/" + shipment(o) + "/ship",
                Map.of("channel_id", channel, "tracking_no", suffix),
                409);
        assertEquals(10, TestDatabase.n(balance(), "on_hand"));
    }

    @Test
    void simulatedSyncReplaysAndUnknownMappingRollsBack() throws Exception {
        write(
                "/mappings",
                Map.of("shop_id", shop, "external_sku", "EXT", "product_id", product),
                200);
        Map<String, Object> b =
                Map.of(
                        "customer_id",
                        customer,
                        "shop_id",
                        shop,
                        "warehouse_id",
                        warehouse,
                        "external_no",
                        suffix,
                        "address",
                        "测试",
                        "lines",
                        List.of(Map.of("external_sku", "EXT", "qty", 2, "price", 20)));
        long o = id(write("/orders/sync", b, 200));
        assertEquals(o, id(write("/orders/sync", b, 200)));
        var bad = new HashMap<>(b);
        bad.put("external_no", suffix + "BAD");
        bad.put("lines", List.of(Map.of("external_sku", "UNKNOWN", "qty", 1, "price", 20)));
        write("/orders/sync", bad, 409);
        assertEquals(1, db.count("SELECT COUNT(*) FROM sales_order WHERE shop_id=?", shop));
    }

    @Test
    void returnInspectionSplitsGoodAndDamaged() throws Exception {
        stock(10);
        long o = order(3);
        ship(o);
        long r = requestReturn(o, 3);
        write(
                "/returns",
                Map.of(
                        "order_id",
                        o,
                        "reason",
                        "超退",
                        "lines",
                        List.of(Map.of("line_id", salesLine(o), "qty", 1))),
                409);
        inspect(r, 2, 1);
        assertEquals(9, TestDatabase.n(balance(), "on_hand"));
        assertEquals(
                new BigDecimal("60.00"),
                db.one(
                                "SELECT amount FROM settlement WHERE kind='CUSTOMER_REFUND' AND"
                                    + " root_id=?",
                                o)
                        .get("amount"));
    }

    @Test
    void rejectedReturnReleasesReturnableQuota() throws Exception {
        stock(5);
        long o = order(1);
        ship(o);
        long r = requestReturn(o, 1);
        write("/returns/" + r + "/reject", Map.of(), 200);
        requestReturn(o, 1);
    }

    @Test
    void invalidInspectionRollsBack() throws Exception {
        stock(10);
        long o = order(2);
        ship(o);
        long r = requestReturn(o, 2);
        write("/returns/" + r + "/approve", Map.of(), 200);
        long l =
                TestDatabase.n(db.one("SELECT id FROM after_sale_line WHERE return_id=?", r), "id");
        write(
                "/returns/" + r + "/receive",
                Map.of("lines", List.of(Map.of("line_id", l, "good_qty", 1, "damaged_qty", 0))),
                409);
        assertEquals(8, TestDatabase.n(balance(), "on_hand"));
        assertEquals(
                "APPROVED", db.one("SELECT status FROM after_sale WHERE id=?", r).get("status"));
    }

    @Test
    void purchaseReturnCannotConsumeReservedStock() throws Exception {
        long p = purchase(5);
        write("/purchases/" + p + "/approve", Map.of(), 200);
        receive(p, 5);
        long o = order(4);
        write("/orders/" + o + "/approve", Map.of(), 200);
        write(
                "/purchases/" + p + "/return",
                Map.of("line_id", purchaseLine(p), "qty", 2, "reason", "退回"),
                409);
        write(
                "/purchases/" + p + "/return",
                Map.of("line_id", purchaseLine(p), "qty", 1, "reason", "退回"),
                200);
        assertEquals(4, TestDatabase.n(balance(), "on_hand"));
        assertEquals(
                1,
                db.count(
                        "SELECT COUNT(*) FROM settlement WHERE root_id=? AND"
                            + " kind='SUPPLIER_REFUND'",
                        p));
    }

    @Test
    void paymentPartialOverpaymentAndIdempotency() throws Exception {
        stock(10);
        long o = order(5);
        ship(o);
        long s = settlement("RECEIVABLE", o);
        String key = UUID.randomUUID().toString();
        var b = Map.<String, Object>of("amount", 40, "method", "BANK");
        write("/settlements/" + s + "/payments", b, 200, key);
        write("/settlements/" + s + "/payments", b, 200, key);
        assertEquals(
                new BigDecimal("40.00"),
                db.one("SELECT paid FROM settlement WHERE id=?", s).get("paid"));
        write("/settlements/" + s + "/payments", Map.of("amount", 61, "method", "BANK"), 409);
        write("/settlements/" + s + "/payments", Map.of("amount", 60, "method", "BANK"), 200);
    }

    @Test
    void customerRefundIsLimitedByActualCollection() throws Exception {
        stock(10);
        long o = order(2);
        ship(o);
        long r = requestReturn(o, 1);
        inspect(r, 1, 0);
        long s = settlement("CUSTOMER_REFUND", o);
        write("/settlements/" + s + "/payments", Map.of("amount", 20, "method", "BANK"), 409);
        write(
                "/settlements/" + settlement("RECEIVABLE", o) + "/payments",
                Map.of("amount", 20, "method", "BANK"),
                200);
        write("/settlements/" + s + "/payments", Map.of("amount", 20, "method", "BANK"), 200);
    }

    @Test
    void supplierRefundIsLimitedByActualPayment() throws Exception {
        long p = purchase(3);
        write("/purchases/" + p + "/approve", Map.of(), 200);
        receive(p, 3);
        write(
                "/purchases/" + p + "/return",
                Map.of("line_id", purchaseLine(p), "qty", 1, "reason", "测试"),
                200);
        long s = settlement("SUPPLIER_REFUND", p);
        write("/settlements/" + s + "/payments", Map.of("amount", 10, "method", "BANK"), 409);
        write(
                "/settlements/" + settlement("PAYABLE", p) + "/payments",
                Map.of("amount", 10, "method", "BANK"),
                200);
        write("/settlements/" + s + "/payments", Map.of("amount", 10, "method", "BANK"), 200);
    }

    @Test
    void countAndTransferRespectReservations() throws Exception {
        stock(10);
        long o = order(4);
        write("/orders/" + o + "/approve", Map.of(), 200);
        write(
                "/inventory/count",
                Map.of(
                        "warehouse_id",
                        warehouse,
                        "product_id",
                        product,
                        "qty",
                        3,
                        "reason",
                        "不合法盘点"),
                409);
        write(
                "/inventory/transfer",
                Map.of(
                        "warehouse_id",
                        warehouse,
                        "target_warehouse_id",
                        target,
                        "product_id",
                        product,
                        "qty",
                        7,
                        "reason",
                        "超调拨"),
                409);
        write(
                "/inventory/transfer",
                Map.of(
                        "warehouse_id",
                        warehouse,
                        "target_warehouse_id",
                        target,
                        "product_id",
                        product,
                        "qty",
                        6,
                        "reason",
                        "测试调拨"),
                200);
        assertEquals(4, TestDatabase.n(balance(), "on_hand"));
        assertEquals(
                6,
                TestDatabase.n(
                        db.one(
                                "SELECT * FROM inventory WHERE warehouse_id=? AND product_id=?",
                                target,
                                product),
                        "on_hand"));
    }

    @Test
    void unauthenticatedReadonlyCsrfAndRoleBoundaries() throws Exception {
        assertEquals(401, mvc.perform(get("/api/orders")).andReturn().getResponse().getStatus());
        assertEquals(
                403,
                request("/orders", Map.of(), UUID.randomUUID().toString(), "viewer", "VIEWER")
                        .getResponse()
                        .getStatus());
        assertEquals(
                403,
                mvc.perform(
                                post("/api/orders")
                                        .with(user("admin").roles("ADMIN"))
                                        .contentType("application/json")
                                        .content("{}"))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        long p = purchase(1);
        write("/purchases/" + p + "/approve", Map.of(), 200);
        assertEquals(
                403,
                request(
                                "/purchases/" + p + "/receive",
                                Map.of(
                                        "lines",
                                        List.of(Map.of("line_id", purchaseLine(p), "qty", 1))),
                                UUID.randomUUID().toString(),
                                "buyer",
                                "BUYER")
                        .getResponse()
                        .getStatus());
        assertEquals(
                403,
                mvc.perform(get("/api/audit").with(user("viewer").roles("VIEWER")))
                        .andReturn()
                        .getResponse()
                        .getStatus());
    }

    @Test
    void loginFailureLogoutDisabledSessionAndPasswordChange() throws Exception {
        String username = "session" + suffix;
        db.insert(
                "INSERT INTO app_user(username,display_name,password_hash,role)"
                    + " VALUES(?,?,?,'VIEWER')",
                username,
                username,
                passwords.encode("Test@12345"));
        assertEquals(
                401,
                mvc.perform(
                                post("/api/auth/login")
                                        .with(csrf())
                                        .param("username", username)
                                        .param("password", "wrong"))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        var login =
                mvc.perform(
                                post("/api/auth/login")
                                        .with(csrf())
                                        .param("username", username)
                                        .param("password", "Test@12345"))
                        .andReturn();
        assertEquals(200, login.getResponse().getStatus());
        var session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);
        assertEquals(
                200,
                mvc.perform(get("/api/auth/me").session(session))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        assertEquals(
                200,
                mvc.perform(
                                post("/api/auth/password")
                                        .session(session)
                                        .with(csrf())
                                        .contentType("application/json")
                                        .content(
                                                "{\"old_password\":\"Test@12345\",\"password\":\"Changed@12345\"}"))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        assertEquals(
                401,
                mvc.perform(get("/api/auth/me").session(session))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        var login2 =
                mvc.perform(
                                post("/api/auth/login")
                                        .with(csrf())
                                        .param("username", username)
                                        .param("password", "Changed@12345"))
                        .andReturn();
        var s2 = (MockHttpSession) login2.getRequest().getSession(false);
        db.update("UPDATE app_user SET active=FALSE WHERE username=?", username);
        assertEquals(
                401,
                mvc.perform(get("/api/auth/me").session(s2)).andReturn().getResponse().getStatus());
        var adminLogin =
                mvc.perform(
                                post("/api/auth/login")
                                        .with(csrf())
                                        .param("username", "admin")
                                        .param("password", "Erp@123456"))
                        .andReturn();
        var s3 = (MockHttpSession) adminLogin.getRequest().getSession(false);
        assertEquals(
                200,
                mvc.perform(post("/api/auth/logout").with(csrf()).session(s3))
                        .andReturn()
                        .getResponse()
                        .getStatus());
    }

    @Test
    void reportsDateSemanticsAndCsvFormulaEscaping() throws Exception {
        stock(10);
        long o = order(2);
        ship(o);
        db.update("UPDATE sales_order SET shipped_at='2020-01-15 12:00:00' WHERE id=?", o);
        var r =
                map(
                        mvc.perform(
                                        get("/api/reports?from=2020-01-15&to=2020-01-15")
                                                .with(user("admin").roles("ADMIN")))
                                .andReturn());
        assertEquals(
                0, new BigDecimal(r.get("gross_sales").toString()).compareTo(new BigDecimal("40")));
        master("CUSTOMER", "FORMULA" + suffix, "=1+1");
        var csv =
                mvc.perform(
                                get("/api/export/masters?q=FORMULA" + suffix)
                                        .with(user("admin").roles("ADMIN")))
                        .andReturn();
        assertTrue(
                csv.getResponse()
                        .getContentAsString(java.nio.charset.StandardCharsets.UTF_8)
                        .contains("'=1+1"));
        assertEquals(
                400,
                mvc.perform(
                                get("/api/reports?from=2020-02-30&to=2020-03-01")
                                        .with(user("admin").roles("ADMIN")))
                        .andReturn()
                        .getResponse()
                        .getStatus());
    }

    @Test
    void userManagementAndSelfProtection() throws Exception {
        long uid =
                id(
                        write(
                                "/users",
                                Map.of(
                                        "username",
                                        "user" + suffix,
                                        "display_name",
                                        "测试账号",
                                        "password",
                                        "Test@12345",
                                        "role",
                                        "VIEWER"),
                                200));
        var update =
                mvc.perform(
                                put("/api/users/" + uid)
                                        .with(user("admin").roles("ADMIN"))
                                        .with(csrf())
                                        .header("Idempotency-Key", UUID.randomUUID().toString())
                                        .contentType("application/json")
                                        .content(
                                                json.writeValueAsString(
                                                        Map.of(
                                                                "display_name",
                                                                "已停用",
                                                                "role",
                                                                "OPERATOR",
                                                                "active",
                                                                false))))
                        .andReturn();
        assertEquals(200, update.getResponse().getStatus());
        assertEquals(false, db.one("SELECT active FROM app_user WHERE id=?", uid).get("active"));
        long admin = TestDatabase.n(db.one("SELECT id FROM app_user WHERE username='admin'"), "id");
        var deny =
                mvc.perform(
                                put("/api/users/" + admin)
                                        .with(user("admin").roles("ADMIN"))
                                        .with(csrf())
                                        .header("Idempotency-Key", UUID.randomUUID().toString())
                                        .contentType("application/json")
                                        .content(
                                                "{\"display_name\":\"admin\",\"role\":\"ADMIN\",\"active\":false}"))
                        .andReturn();
        assertEquals(409, deny.getResponse().getStatus());
    }

    @Test
    void allListAndDetailEndpointsAreUsable() throws Exception {
        stock(5);
        long o = order(1);
        ship(o);
        long p = purchase(1);
        long r = requestReturn(o, 1);
        long s = settlement("RECEIVABLE", o);
        for (String resource :
                List.of(
                        "products",
                        "masters",
                        "mappings",
                        "purchases",
                        "orders",
                        "inventory",
                        "ledger",
                        "operations",
                        "shipments",
                        "returns",
                        "settlements",
                        "audit",
                        "users")) {
            assertEquals(
                    200,
                    mvc.perform(
                                    get("/api/" + resource + "?q=" + suffix + "&page=1&size=15")
                                            .with(user("admin").roles("ADMIN")))
                            .andReturn()
                            .getResponse()
                            .getStatus(),
                    resource);
        }
        for (var entry :
                Map.of(
                                "orders",
                                o,
                                "purchases",
                                p,
                                "shipments",
                                shipment(o),
                                "returns",
                                r,
                                "settlements",
                                s)
                        .entrySet())
            assertEquals(
                    200,
                    mvc.perform(
                                    get("/api/detail/" + entry.getKey() + "/" + entry.getValue())
                                            .with(user("admin").roles("ADMIN")))
                            .andReturn()
                            .getResponse()
                            .getStatus(),
                    entry.getKey());
    }

    @Test
    void concurrentOrdersCannotOversellLastItem() throws Exception {
        stock(1);
        long a = order(1), b = order(1);
        var codes =
                parallel(
                        () ->
                                request(
                                                "/orders/" + a + "/approve",
                                                Map.of(),
                                                UUID.randomUUID().toString(),
                                                "admin",
                                                "ADMIN")
                                        .getResponse()
                                        .getStatus(),
                        () ->
                                request(
                                                "/orders/" + b + "/approve",
                                                Map.of(),
                                                UUID.randomUUID().toString(),
                                                "concurrent",
                                                "ADMIN")
                                        .getResponse()
                                        .getStatus());
        Collections.sort(codes);
        assertEquals(List.of(200, 409), codes);
        assertEquals(1, TestDatabase.n(balance(), "reserved"));
    }

    @Test
    void concurrentPaymentCannotExceedOutstanding() throws Exception {
        stock(10);
        long o = order(5);
        ship(o);
        long s = settlement("RECEIVABLE", o);
        var body = Map.<String, Object>of("amount", 60, "method", "BANK");
        var codes =
                parallel(
                        () ->
                                request(
                                                "/settlements/" + s + "/payments",
                                                body,
                                                UUID.randomUUID().toString(),
                                                "admin",
                                                "ADMIN")
                                        .getResponse()
                                        .getStatus(),
                        () ->
                                request(
                                                "/settlements/" + s + "/payments",
                                                body,
                                                UUID.randomUUID().toString(),
                                                "concurrent",
                                                "ADMIN")
                                        .getResponse()
                                        .getStatus());
        Collections.sort(codes);
        assertEquals(List.of(200, 409), codes);
        assertEquals(
                new BigDecimal("60.00"),
                db.one("SELECT paid FROM settlement WHERE id=?", s).get("paid"));
    }

    List<Integer> parallel(Callable<Integer> a, Callable<Integer> b) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var latch = new CountDownLatch(2);
        try {
            var tasks = List.of(a, b);
            var futures = new ArrayList<Future<Integer>>();
            for (var task : tasks)
                futures.add(
                        pool.submit(
                                () -> {
                                    latch.countDown();
                                    assertTrue(latch.await(5, TimeUnit.SECONDS));
                                    return task.call();
                                }));
            var result = new ArrayList<Integer>();
            for (var f : futures) result.add(f.get(20, TimeUnit.SECONDS));
            return result;
        } finally {
            pool.shutdownNow();
        }
    }
}
