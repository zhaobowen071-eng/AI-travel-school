package com.travel.platform.ai;

import com.travel.platform.config.AppConfig;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * DeepSeek API HTTP client.
 * Handles HTTP communication with the DeepSeek Chat Completions API.
 * Includes connection/read timeout, exponential backoff retry, and error handling.
 *
 * <p>API endpoint: POST {DEEPSEEK_BASE_URL}/v1/chat/completions</p>
 */
public class DeepSeekClient {

    private final String baseUrl;
    private final String apiKey;
    private final int connectTimeout;
    private final int readTimeout;
    private final int maxRetries;

    public DeepSeekClient() {
        this.baseUrl = AppConfig.getDeepseekBaseUrl();
        this.apiKey = AppConfig.getDeepseekApiKey();
        this.connectTimeout = AppConfig.getDeepseekConnectTimeout();
        this.readTimeout = AppConfig.getDeepseekReadTimeout();
        this.maxRetries = AppConfig.getDeepseekMaxRetries();
    }

    /**
     * Send a chat completion request to DeepSeek API.
     * Retries only on retryable errors (5xx, network timeout, 429).
     * Non-retryable errors (4xx client errors) are thrown immediately.
     *
     * @param requestJson the full request body JSON (model, messages, temperature, etc.)
     * @return the raw API response JSON string
     * @throws AIException if the AI API returns an error
     */
    public String chatCompletion(String requestJson) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new AIException("未配置DEEPSEEK_API_KEY，无法生成AI行程", false);
        }
        String apiUrl = baseUrl + "/v1/chat/completions";
        AIException lastRetryableException = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                if (attempt > 0) {
                    long backoffMs = (long) Math.pow(2, attempt) * 1000L;
                    System.out.println("[DeepSeekClient] Retry attempt " + attempt
                            + " after " + (backoffMs / 1000) + "s...");
                    Thread.sleep(backoffMs);
                }
                return doRequest(apiUrl, requestJson);
            } catch (AIException e) {
                if (!e.isRetryable()) {
                    // Non-retryable error: fail immediately without retry
                    throw e;
                }
                lastRetryableException = e;
                System.err.println("[DeepSeekClient] Attempt " + (attempt + 1)
                        + " failed (retryable): " + e.getMessage());
                if (attempt >= maxRetries) {
                    break;
                }
                // Continue to retry
            } catch (RuntimeException e) {
                // Unexpected runtime exceptions: treat as retryable
                lastRetryableException = new AIException(
                        "Unexpected error: " + e.getMessage(), true, e);
                System.err.println("[DeepSeekClient] Attempt " + (attempt + 1)
                        + " failed (unexpected): " + e.getMessage());
                if (attempt >= maxRetries) {
                    break;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AIException("AI request interrupted", false, e);
            }
        }

        throw new AIException("AI服务暂时不可用，请稍后重试: "
                + (lastRetryableException != null
                        ? lastRetryableException.getMessage() : "Unknown error"),
                false, lastRetryableException);
    }

    private String doRequest(String apiUrl, String requestJson) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(apiUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setDoOutput(true);
            conn.setDoInput(true);

            // Write request body
            byte[] requestBytes = requestJson.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBytes);
                os.flush();
            }

            int statusCode = conn.getResponseCode();

            // Read response body (from error stream for non-200 codes)
            java.io.InputStream inputStream;
            if (statusCode >= 200 && statusCode < 300) {
                inputStream = conn.getInputStream();
            } else {
                inputStream = conn.getErrorStream();
            }

            StringBuilder responseBody = new StringBuilder();
            if (inputStream != null) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        responseBody.append(line);
                    }
                }
            }

            String responseStr = responseBody.toString();

            // Handle HTTP status codes
            if (statusCode == 200) {
                return responseStr;
            } else if (statusCode == 429) {
                // Rate limited - check Retry-After header, then retry
                String retryAfter = conn.getHeaderField("Retry-After");
                int waitSeconds = 2;
                if (retryAfter != null) {
                    try {
                        waitSeconds = Integer.parseInt(retryAfter);
                    } catch (NumberFormatException ignored) {
                        // Use default
                    }
                }
                System.out.println("[DeepSeekClient] Rate limited (429), "
                        + "Retry-After: " + waitSeconds + "s");
                try {
                    Thread.sleep(waitSeconds * 1000L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                throw new AIException("DeepSeek API rate limited (429): " + responseStr, true);
            } else if (statusCode >= 500) {
                // Server error - retryable
                throw new AIException("DeepSeek API server error (" + statusCode
                        + "): " + responseStr, true);
            } else {
                // 4xx client error (except 429) - not retryable
                throw new AIException("DeepSeek API client error (" + statusCode
                        + "): " + responseStr, false);
            }
        } catch (java.net.SocketTimeoutException e) {
            throw new AIException("AI请求超时，请稍后重试", true, e);
        } catch (java.io.IOException e) {
            throw new AIException("AI网络连接异常: " + e.getMessage(), true, e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
