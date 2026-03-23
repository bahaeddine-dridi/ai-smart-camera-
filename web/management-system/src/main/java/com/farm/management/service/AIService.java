package com.farm.management.service;

import com.farm.management.config.AIProperties;
import com.farm.management.dto.AIClothesResult;
import com.farm.management.dto.AIFaceResult;
import com.farm.management.dto.AIProcessRequest;
import com.farm.management.dto.FaceRegisterRequest;
import com.farm.management.dto.FaceRegisterResponse;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIService {

    private final RestTemplate restTemplate;
    private final AIProperties properties;

    @Retryable(retryFor = Exception.class, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2.0))
    public AIFaceResult callFaceRecognition(AIProcessRequest request) {
        String url = properties.faceUrl();
        HttpEntity<Map<String, String>> entity = buildRequestEntity(request);
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                new ParameterizedTypeReference<>() {
                }
        );

        Map<String, Object> body = response.getBody();
        if (body == null) {
            throw new IllegalStateException("Empty response from face recognition service");
        }

        String employeeId = "unknown";
        Double confidence = 0.0;

        Object rawResults = body.get("results");
        if (rawResults instanceof List<?> results && !results.isEmpty() && results.get(0) instanceof Map<?, ?> first) {
            Object firstEmployee = first.get("employeeId");
            if (firstEmployee != null) {
                employeeId = firstEmployee.toString();
            }
            confidence = parseDouble(first.get("confidence"));
        }

        String timestamp = extractTimestamp(body, request.timestamp());

        return new AIFaceResult(employeeId, confidence, request.cameraId(), timestamp);
    }

    @Retryable(retryFor = Exception.class, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2.0))
    public AIClothesResult callClothesDetection(AIProcessRequest request) {
        String url = properties.clothesUrl();
        HttpEntity<Map<String, String>> entity = buildRequestEntity(request);
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                new ParameterizedTypeReference<>() {
                }
        );

        Map<String, Object> body = response.getBody();
        if (body == null) {
            throw new IllegalStateException("Empty response from clothes detection service");
        }

        String color = String.valueOf(body.getOrDefault("dominantColor", "NONE"));
        Integer count = 0;

        Object rawCounts = body.get("counts");
        if (rawCounts instanceof List<?> counts) {
            for (Object entry : counts) {
                if (!(entry instanceof Map<?, ?> item)) {
                    continue;
                }
                Object rawItemColor = item.get("color");
                String itemColor = rawItemColor == null ? "NONE" : rawItemColor.toString();
                if (itemColor.equalsIgnoreCase(color)) {
                    count = parseInt(item.get("count"));
                    break;
                }
            }
        }

        String timestamp = extractTimestamp(body, request.timestamp());

        return new AIClothesResult(color, count, request.cameraId(), timestamp);
    }

        @Retryable(
            retryFor = Exception.class,
            noRetryFor = IllegalArgumentException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2.0)
        )
        public FaceRegisterResponse callFaceRegister(FaceRegisterRequest request) {
        String url = UriComponentsBuilder.fromUriString(properties.faceUrl().replace("/face-recognition", "/face-register"))
            .queryParam("employeeId", request.employeeId())
            .toUriString();

        HttpEntity<Map<String, String>> entity = buildImagePayloadEntity(
            request.cameraId(),
            request.timestamp(),
            request.imageBase64()
        );

        ResponseEntity<Map<String, Object>> response;
        try {
            response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                new ParameterizedTypeReference<>() {
                }
            );
        } catch (HttpStatusCodeException ex) {
            String responseBody = ex.getResponseBodyAsString();
            String message = responseBody == null || responseBody.isBlank() ? ex.getMessage() : responseBody;
            throw new IllegalArgumentException("Face registration failed: " + message, ex);
        }

        Map<String, Object> body = response.getBody();
        if (body == null) {
            throw new IllegalStateException("Empty response from face register service");
        }

        return new FaceRegisterResponse(
            String.valueOf(body.getOrDefault("employeeId", request.employeeId())),
            String.valueOf(body.getOrDefault("status", "unknown")),
            String.valueOf(body.getOrDefault("message", "No message"))
        );
        }

    @Recover
    public FaceRegisterResponse recoverFaceRegister(Exception ex, FaceRegisterRequest request) {
        log.error("Face register call failed after retries for employeeId={}", request.employeeId(), ex);
        throw new IllegalArgumentException("Face registration failed: " + ex.getMessage(), ex);
    }

    @Recover
    public AIFaceResult recoverFace(Exception ex, AIProcessRequest request) {
        log.error("Face service call failed after retries for cameraId={}", request.cameraId(), ex);
        return new AIFaceResult("unknown", 0.0, request.cameraId(), request.timestamp());
    }

    @Recover
    public AIClothesResult recoverClothes(Exception ex, AIProcessRequest request) {
        log.error("Clothes service call failed after retries for cameraId={}", request.cameraId(), ex);
        return new AIClothesResult("NONE", 0, request.cameraId(), request.timestamp());
    }

    private HttpEntity<Map<String, String>> buildRequestEntity(AIProcessRequest request) {
        return buildImagePayloadEntity(request.cameraId(), request.timestamp(), request.imageBase64());
    }

    private HttpEntity<Map<String, String>> buildImagePayloadEntity(String cameraId, String timestamp, String imageBase64) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
            headers.add("X-API-Key", properties.apiKey());
        }

        Map<String, String> payload = Map.of(
            "cameraId", cameraId == null ? "" : cameraId,
            "timestamp", timestamp == null ? "" : timestamp,
            "imageBase64", imageBase64 == null ? "" : imageBase64
        );

        return new HttpEntity<>(payload, headers);
    }

    private Double parseDouble(Object raw) {
        if (raw == null) {
            return 0.0;
        }
        if (raw instanceof Number number) {
            return number.doubleValue();
        }
        return Double.parseDouble(raw.toString());
    }

    private Integer parseInt(Object raw) {
        if (raw == null) {
            return 0;
        }
        if (raw instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(raw.toString());
    }

    private String extractTimestamp(Map<String, Object> body, String fallback) {
        Object rawTimestamp = body.get("timestamp");
        if (rawTimestamp == null || rawTimestamp.toString().isBlank()) {
            return fallback;
        }
        return rawTimestamp.toString();
    }
}
