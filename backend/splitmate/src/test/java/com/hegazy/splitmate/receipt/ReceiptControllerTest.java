package com.hegazy.splitmate.receipt;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ReceiptControllerTest {
    private HttpServer server;
    private MockMvc mvc;
    private final AtomicReference<String> request = new AtomicReference<>();
    private final byte[] jpeg = {-1, -40, -1, -32};

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        mvc = MockMvcBuilders.standaloneSetup(new ReceiptController(
                "http://127.0.0.1:" + server.getAddress().getPort())).build();
    }

    @AfterEach
    void stop() { server.stop(0); }

    private void respond(int status, String json) {
        server.createContext("/ocr/", exchange -> {
            try (exchange) {
                request.set(exchange.getRequestMethod() + " " + new String(
                        exchange.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1));
                byte[] data = json.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, data.length);
                exchange.getResponseBody().write(data);
            }
        });
    }

    private org.springframework.mock.web.MockHttpServletResponse scan(byte[] data) throws Exception {
        return mvc.perform(multipart("/api/v1/receipts/scan")
                .file(new MockMultipartFile("file", "private.jpg", "image/jpeg", data)))
                .andReturn().getResponse();
    }

    @Test
    void forwardsMultipartAndReturnsReceipt() throws Exception {
        respond(200, """
                {"merchant_name":"Market","total_amount":2.45,
                 "line_items":[{"item_name":"Tea","item_quantity":1,"item_price":2.45}]}
                """);
        var result = scan(jpeg);
        assertEquals(200, result.getStatus());
        assertTrue(request.get().startsWith("POST "));
        assertTrue(request.get().contains("name=\"file\""));
        assertTrue(request.get().contains("image/jpeg"));
        assertFalse(request.get().contains("private.jpg"));
        assertTrue(result.getContentAsString().contains("Tea"));
        assertTrue(result.getContentAsString().contains("2.45"));
    }

    @Test
    void rejectsInvalidUploads() throws Exception {
        assertEquals(400, scan(new byte[0]).getStatus());
        assertEquals(415, scan(new byte[10]).getStatus());
        assertEquals(413, scan(new byte[5242881]).getStatus());
    }

    @Test
    void protectsProviderDetails() throws Exception {
        respond(500, "private provider error");
        var result = scan(jpeg);
        assertEquals(502, result.getStatus());
        assertFalse(result.getContentAsString().contains("private"));
    }

    @Test
    void rejectsIncompleteResults() throws Exception {
        respond(200, "{}");
        assertEquals(502, scan(jpeg).getStatus());
    }
}
