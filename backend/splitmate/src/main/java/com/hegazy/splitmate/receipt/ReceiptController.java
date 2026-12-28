package com.hegazy.splitmate.receipt;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("ocr")
public class ReceiptController {
    private static final byte[] PNG = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static final byte[] JPEG = {-1, -40, -1};
    private final RestClient client;

    public ReceiptController(@Value("${receipt.ocr.url:http://127.0.0.1:8000}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(90000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public record Item(String item_name, BigDecimal item_quantity, BigDecimal item_price) {}
    public record Receipt(String merchant_name, String merchant_address, String transaction_date,
                          String transaction_time, BigDecimal total_amount, List<Item> line_items) {}

    @PostMapping(path = "/api/v1/receipts/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Receipt scan(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (file.getSize() > 5 * 1024 * 1024) throw new ResponseStatusException(HttpStatus.valueOf(413));

        byte[] bytes = file.getBytes();
        boolean png = Arrays.equals(Arrays.copyOf(bytes, PNG.length), PNG);
        if (!png && !Arrays.equals(Arrays.copyOf(bytes, JPEG.length), JPEG)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }

        var body = new LinkedMultiValueMap<String, Object>();
        var headers = new HttpHeaders();
        headers.setContentType(png ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG);
        headers.setContentDispositionFormData("file", png ? "receipt.png" : "receipt.jpg");
        body.add("file", new HttpEntity<>(new ByteArrayResource(bytes), headers));
        try {
            Receipt receipt = client.post().uri("/ocr/").contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body).retrieve().body(Receipt.class);
            if (receipt == null || receipt.total_amount() == null || receipt.line_items() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Incomplete receipt");
            }
            return receipt;
        } catch (ResourceAccessException ex) {
            var status = ex.getMostSpecificCause() instanceof SocketTimeoutException
                    ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.SERVICE_UNAVAILABLE;
            throw new ResponseStatusException(status, "Receipt service unavailable");
        } catch (RestClientException ex) {
            // Provider errors can contain private receipt details.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Receipt processing failed");
        }
    }
}
