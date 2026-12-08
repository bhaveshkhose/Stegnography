package com.example.stegnography.controller;

import com.example.stegnography.response.ApiResponse;
import com.example.stegnography.response.SecureEncodeResult;
import com.example.stegnography.service.SecureSteganographyService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;


@RestController
@RequestMapping("/api/steganography/secure")
public class SecureSteganographyController {

    private final SecureSteganographyService secureSteganographyService;

    public SecureSteganographyController(SecureSteganographyService secureSteganographyService) {
        this.secureSteganographyService = secureSteganographyService;
    }

    @PostMapping(value = "/encode", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> encode(
            @RequestParam("image") MultipartFile image,
            @RequestParam("message") String message,
            @RequestParam("password") String password,
            @RequestParam(value = "lsbDepth", defaultValue = "1") int lsbDepth
    ) {
        SecureEncodeResult result = secureSteganographyService.encode(image, message, password, lsbDepth);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(result.getDownloadFileName(), StandardCharsets.UTF_8)
                .build());
        headers.add("X-LSB-Depth", String.valueOf(result.getLsbDepth()));
        headers.add("X-Message-Bytes", String.valueOf(result.getMessageBytes()));
        headers.add("X-Embedded-Payload-Bytes", String.valueOf(result.getEmbeddedPayloadBytes()));
        headers.setCacheControl("no-store");
        return ResponseEntity.ok().headers(headers).body(result.getImageBytes());
    }

    @PostMapping(value = "/decode", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<String>> decode(
            @RequestParam("image") MultipartFile image,
            @RequestParam("password") String password,
            @RequestParam(value = "lsbDepth", defaultValue = "0") int lsbDepth
    ) {
        String message = secureSteganographyService.decode(image, password, lsbDepth);
        return ResponseEntity.ok(ApiResponse.success("Message extracted successfully", message));
    }
}
