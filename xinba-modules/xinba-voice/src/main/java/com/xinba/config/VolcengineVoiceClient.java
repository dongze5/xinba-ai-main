package com.xinba.config;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xinba.common.core.exception.ServiceException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 火山引擎声音服务 HTTP 客户端
 * - 语音合成：V3 大模型 HTTP Chunked 单向流式（X-Api-Key 鉴权）
 * - 声音复刻：V3 一键训练 voice_clone + get_voice 状态查询（X-Api-Key 鉴权，无需 license）
 * - 旧 V1 mega_tts/audio/upload + mega_tts/status（Bearer 鉴权）已弃用
 *
 * @author xinba
 * @date 2026-07-28
 */
@Slf4j
@Component
public class VolcengineVoiceClient {

    private static final String DEFAULT_TTS_URL = "https://openspeech.bytedance.com/api/v3/tts/unidirectional";
    // V3 声音复刻（一键训练）接口
    private static final String DEFAULT_CLONE_URL = "https://openspeech.bytedance.com/api/v3/tts/voice_clone";
    private static final String DEFAULT_STATUS_URL = "https://openspeech.bytedance.com/api/v3/tts/get_voice";
    // 旧 V1 mega_tts（已弃用）
    @Deprecated
    private static final String DEPRECATED_V1_CLONE_URL = "https://openspeech.bytedance.com/api/v1/mega_tts/audio/upload";
    @Deprecated
    private static final String DEPRECATED_V1_STATUS_URL = "https://openspeech.bytedance.com/api/v1/mega_tts/status";

    private final OkHttpClient okHttpClient;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public VolcengineVoiceClient() {
        this.okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    /**
     * 语音合成（V3 大模型 HTTP Chunked 单向流式）
     *
     * @return 拼接后的 mp3 字节数组
     */
    public byte[] synth(String ttsUrl, String apiKey, String resourceId, String speaker, String text, String prompt, Integer speechRate) throws IOException {
        String url = StrUtil.isNotBlank(ttsUrl) ? ttsUrl : DEFAULT_TTS_URL;

        Map<String, Object> audioParams = new LinkedHashMap<>();
        audioParams.put("format", "mp3");
        audioParams.put("sample_rate", 24000);
        // 语速 speech_rate：取值范围 [-50, 100]，100=2.0倍速，-50=0.5倍速；缺省 0（1.0倍速）
        audioParams.put("speech_rate", speechRate != null ? speechRate : 0);

        Map<String, Object> reqParams = new LinkedHashMap<>();
        reqParams.put("text", text);
        reqParams.put("speaker", speaker);
        reqParams.put("audio_params", audioParams);

        // 克隆音色（控制台预创建的复刻音色，如 S_1EJE2sq02；兼容旧 xinba 前缀数据）以 "S_"/"xinba" 开头，
        // 平台音色（2.0 大模型，如 zh_ 前缀）不以 S_/xinba 开头；仅在平台音色且填写了语音指令 prompt 时传入 additions 字段
        boolean isPlatform = !speaker.startsWith("S_") && !speaker.startsWith("xinba");
        if (isPlatform && StrUtil.isNotBlank(prompt)) {
            Map<String, Object> additionsMap = new LinkedHashMap<>();
            additionsMap.put("context_texts", List.of(prompt));
            // 火山引擎 Go 后端 req_params.additions 字段定义为 string 类型，必须将 JSON 对象转为字符串格式透传
            String additionsStr = objectMapper.writeValueAsString(additionsMap);
            reqParams.put("additions", additionsStr);
        }

        Map<String, Object> req = new LinkedHashMap<>();
        req.put("user", Map.of("uid", "xinba"));
        req.put("req_params", reqParams);

        String json = objectMapper.writeValueAsString(req);
        log.info("【火山语音合成请求 Payload】: {}", json);
        Request httpRequest = new Request.Builder()
                .url(url)
                .addHeader("X-Api-Key", apiKey)
                .addHeader("X-Api-Resource-Id", resourceId)
                .addHeader("X-Api-Request-Id", UUID.randomUUID().toString())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(json, MediaType.get("application/json")))
                .build();

        try (Response response = okHttpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                String err = response.body() != null ? response.body().string() : "无响应体";
                log.error("【火山语音合成调用 HTTP 状态码异常】: HTTP {} - {}", response.code(), err);
                throw new ServiceException("火山语音合成调用失败: " + response.code() + " " + err);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (BufferedSource source = response.body().source()) {
                while (!source.exhausted()) {
                    String line = source.readUtf8Line();
                    if (line == null) {
                        break;
                    }
                    JsonNode node = objectMapper.readTree(line);
                    if (node.has("code")) {
                        int code = node.get("code").asInt();
                        if (code != 0 && code != 20000000) {
                            String msg = node.has("message") ? node.get("message").asText() : (node.has("msg") ? node.get("msg").asText() : line);
                            log.error("【火山语音合成服务端返回错误 code={}】: {}", code, msg);
                            throw new ServiceException("火山语音合成调用错误(" + code + "): " + msg);
                        }
                    }
                    if (node.has("data") && !node.get("data").isNull()) {
                        JsonNode dataNode = node.get("data");
                        String b64 = null;
                        if (dataNode.isTextual()) {
                            b64 = dataNode.asText();
                        } else if (dataNode.isObject() && dataNode.has("audio")) {
                            b64 = dataNode.get("audio").asText();
                        }
                        if (StrUtil.isNotBlank(b64)) {
                            out.write(Base64.getDecoder().decode(b64));
                        }
                    }
                    if (node.has("code") && node.get("code").asInt() == 20000000) {
                        break;
                    }
                }
            }
            if (out.size() < 500) {
                String rawText = out.toString(java.nio.charset.StandardCharsets.UTF_8);
                log.warn("【火山语音合成 Warning】生成的音频数据较小 ({} bytes)，原始响应内容: {}", out.size(), rawText);
            }
            return out.toByteArray();
        }
    }

    /**
     * 声音复刻训练提交（V3 voice_clone，X-Api-Key 鉴权，无需 license）
     *
     * @param cloneUrl        接口地址（缺省 V3 默认）
     * @param apiKey          火山 X-Api-Key（与 TTS 同源）
     * @param speakerId       音色代号（speaker_id，对应控制台预创建的复刻音色，如 S_1EJE2sq02；不走后付费 custom_speaker_id）
     * @param audioBytes      原始音频字节
     * @param audioFormat     音频格式 wav/mp3/ogg/m4a/aac/pcm 等
     * @param text            参考文本（可空，用于校验音频与文本差异）
     * @param language        语种 0=中文（默认）
     * @return 提交结果（含返回的训练状态、speaker_id、demo_audio、model_type）
     */
    public VoiceCloneResult voiceClone(String cloneUrl, String apiKey, String speakerId,
                                       byte[] audioBytes, String audioFormat, String text, Integer language) throws IOException {
        String url = StrUtil.isNotBlank(cloneUrl) ? cloneUrl : DEFAULT_CLONE_URL;

        // audio 为扁平的 base64 音频字符串；format 独立顶层字段
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("speaker_id", speakerId);
        body.put("audio", Base64.getEncoder().encodeToString(audioBytes));
        body.put("format", audioFormat);
        if (StrUtil.isNotBlank(text)) {
            body.put("text", text);
        }
        body.put("language", language != null ? language : 0);

        String json = objectMapper.writeValueAsString(body);
        log.info("【火山声音复刻提交 VoiceClone Payload speakerId={}】: {}", speakerId, json);
        Request httpRequest = new Request.Builder()
                .url(url)
                .addHeader("X-Api-Key", apiKey)
                .addHeader("X-Api-Request-Id", UUID.randomUUID().toString())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(json, MediaType.get("application/json")))
                .build();

        try (Response response = okHttpClient.newCall(httpRequest).execute()) {
            String respStr = response.body() != null ? response.body().string() : "{}";
            if (!response.isSuccessful()) {
                throw new ServiceException("火山声音复刻提交失败: " + response.code() + " " + respStr);
            }
            JsonNode node = objectMapper.readTree(respStr);
            VoiceCloneResult r = new VoiceCloneResult();
            if (node.has("code")) {
                r.setCode(node.get("code").asInt());
            }
            if (node.has("message")) {
                r.setMessage(node.get("message").asText());
            }
            if (node.has("speaker_id")) {
                r.setSpeakerId(node.get("speaker_id").asText());
            }
            if (node.has("status")) {
                r.setStatus(node.get("status").asInt());
            }
            if (node.has("demo_audio")) {
                r.setDemoAudio(node.get("demo_audio").asText());
            }
            if (node.has("model_type")) {
                r.setModelType(node.get("model_type").asInt());
            }
            // 业务码非成功（0 / 20000000）时视为提交失败
            if (r.getCode() != 0 && r.getCode() != 20000000) {
                throw new ServiceException("火山声音复刻提交失败(" + r.getCode() + "): " + r.getMessage());
            }
            return r;
        }
    }

    /**
     * 查询声音复刻训练状态（V3 get_voice，X-Api-Key 鉴权）
     *
     * @param statusUrl       接口地址（缺省 V3 默认）
     * @param apiKey          火山 X-Api-Key
     * @param speakerId       音色代号（speaker_id，对应控制台预创建的复刻音色）
     */
    public VoiceCloneResult queryVoiceCloneStatus(String statusUrl, String apiKey, String speakerId) throws IOException {
        String url = StrUtil.isNotBlank(statusUrl) ? statusUrl : DEFAULT_STATUS_URL;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("speaker_id", speakerId);
        String json = objectMapper.writeValueAsString(body);
        Request httpRequest = new Request.Builder()
                .url(url)
                .addHeader("X-Api-Key", apiKey)
                .addHeader("X-Api-Request-Id", UUID.randomUUID().toString())
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(json, MediaType.get("application/json")))
                .build();

        try (Response response = okHttpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new ServiceException("火山声音复刻状态查询失败: " + response.code());
            }
            JsonNode node = objectMapper.readTree(response.body().string());
            VoiceCloneResult r = new VoiceCloneResult();
            if (node.has("code")) {
                r.setCode(node.get("code").asInt());
            }
            if (node.has("message")) {
                r.setMessage(node.get("message").asText());
            }
            if (node.has("status")) {
                r.setStatus(node.get("status").asInt());
            }
            if (node.has("demo_audio")) {
                r.setDemoAudio(node.get("demo_audio").asText());
            }
            if (node.has("model_type")) {
                r.setModelType(node.get("model_type").asInt());
            }
            return r;
        }
    }

    /**
     * 调用火山引擎 ListSpeakers OpenAPI (Version 2025-05-20) 获取官方平台音色试听链接
     */
    public List<Map<String, Object>> listSpeakers(String accessKey, String secretKey) {
        if (StrUtil.isBlank(accessKey) || StrUtil.isBlank(secretKey)) {
            log.warn("火山 AccessKey 或 SecretKey 未配置，跳过自动获取音色列表");
            return List.of();
        }

        String service = "speech_saas_prod";
        String region = "cn-beijing";
        String action = "ListSpeakers";
        String version = "2025-05-20";
        String method = "POST";
        String host = "open.volcengineapi.com";
        String path = "/";

        // 1. 构建 Request Body 和 Hash
        String body = "{\"ResourceIDs\":[\"seed-tts-2.0\"],\"Page\":1,\"Limit\":100}";
        byte[] bodyBytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        String bodySha256 = cn.hutool.crypto.SecureUtil.sha256(body);

        // 2. 准备时间戳（UTC）
        java.time.LocalDateTime now = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC);
        String xDate = now.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"));
        String dateShort = xDate.substring(0, 8); // yyyyMMdd

        // 3. 构建 Canonical Request
        String canonicalQueryString = "Action=" + action + "&Version=" + version;
        String canonicalHeaders = "content-type:application/json; charset=utf-8\nhost:" + host + "\nx-content-sha256:" + bodySha256 + "\nx-date:" + xDate + "\n";
        String signedHeaders = "content-type;host;x-content-sha256;x-date";
        String canonicalRequest = method + "\n" + path + "\n" + canonicalQueryString + "\n" + canonicalHeaders + "\n" + signedHeaders + "\n" + bodySha256;
        String canonicalRequestSha256 = cn.hutool.crypto.SecureUtil.sha256(canonicalRequest);

        // 4. 构建 String to Sign
        String credentialScope = dateShort + "/" + region + "/" + service + "/request";
        String stringToSign = "HMAC-SHA256\n" + xDate + "\n" + credentialScope + "\n" + canonicalRequestSha256;

        // 5. 计算 Signing Key
        byte[] kDate = hmacSHA256(secretKey.getBytes(java.nio.charset.StandardCharsets.UTF_8), dateShort);
        byte[] kRegion = hmacSHA256(kDate, region);
        byte[] kService = hmacSHA256(kRegion, service);
        byte[] kSigning = hmacSHA256(kService, "request");

        // 6. 计算 Signature
        byte[] signatureBytes = hmacSHA256(kSigning, stringToSign);
        String signature = cn.hutool.core.util.HexUtil.encodeHexStr(signatureBytes);

        // 7. 组装 Authorization Header
        String authorization = "HMAC-SHA256 Credential=" + accessKey + "/" + credentialScope + ", SignedHeaders=" + signedHeaders + ", Signature=" + signature;

        // 8. 发送 POST 请求
        String url = "https://" + host + "/?" + canonicalQueryString;
        Request httpRequest = new Request.Builder()
                .url(url)
                .addHeader("Authorization", authorization)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .addHeader("X-Date", xDate)
                .addHeader("X-Content-Sha256", bodySha256)
                .post(RequestBody.create(bodyBytes, MediaType.get("application/json; charset=utf-8")))
                .build();

        try (Response response = okHttpClient.newCall(httpRequest).execute()) {
            String respStr = response.body() != null ? response.body().string() : "{}";
            if (!response.isSuccessful()) {
                throw new ServiceException("调用火山音色列表 OpenAPI 失败: " + response.code() + " " + respStr);
            }
            JsonNode root = objectMapper.readTree(respStr);
            if (root.has("ResponseMetadata") && root.get("ResponseMetadata").has("Error")) {
                JsonNode errNode = root.get("ResponseMetadata").get("Error");
                throw new ServiceException("火山音色列表服务报错: " + errNode.get("Code").asText() + " " + errNode.get("Message").asText());
            }

            List<Map<String, Object>> speakers = new java.util.ArrayList<>();
            if (root.has("Result") && root.get("Result").has("Speakers")) {
                JsonNode listNode = root.get("Result").get("Speakers");
                for (JsonNode item : listNode) {
                    Map<String, Object> sp = new LinkedHashMap<>();
                    sp.put("voiceType", item.get("VoiceType").asText());
                    sp.put("name", item.get("Name").asText());
                    sp.put("description", item.has("Description") ? item.get("Description").asText() : "");
                    sp.put("trialUrl", item.has("TrialURL") ? item.get("TrialURL").asText() : "");
                    sp.put("avatar", item.has("Avatar") ? item.get("Avatar").asText() : "");
                    sp.put("gender", item.has("Gender") ? item.get("Gender").asText() : "");
                    sp.put("age", item.has("Age") ? item.get("Age").asText() : "");
                    sp.put("emoji", item.has("Emoji") ? item.get("Emoji").asText() : "");

                    String flag = "";
                    if (item.has("Languages") && item.get("Languages").isArray() && item.get("Languages").size() > 0) {
                        JsonNode lang0 = item.get("Languages").get(0);
                        if (lang0.has("Flag")) {
                            flag = lang0.get("Flag").asText();
                        }
                    }
                    sp.put("languageFlag", flag);

                    String category = "";
                    if (item.has("Categories") && item.get("Categories").isArray() && item.get("Categories").size() > 0) {
                        JsonNode catObj = item.get("Categories").get(0);
                        if (catObj.has("Categories") && catObj.get("Categories").isArray() && catObj.get("Categories").size() > 0) {
                            category = catObj.get("Categories").get(0).asText();
                        }
                    }
                    sp.put("category", category);

                    speakers.add(sp);
                }
            }
            return speakers;
        } catch (Exception e) {
            log.error("火山 ListSpeakers OpenAPI 调用异常", e);
            throw new ServiceException("火山音色同步失败: " + e.getMessage());
        }
    }

    private byte[] hmacSHA256(byte[] key, String data) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("HmacSHA256 算法初始化失败", e);
        }
    }

    @Data
    public static class VoiceCloneResult {
        /** 业务状态码，0 / 20000000 为成功 */
        private int code;
        /** 业务状态信息 */
        private String message;
        /** 唯一音色代号（响应返回） */
        private String speakerId;
        /** 训练状态：0未找到 1训练中 2成功 3失败 4active */
        private int status;
        /** 试听音频（Success 时返回，1 小时有效） */
        private String demoAudio;
        /** 复刻模型类型：复刻 2.0 = 5 */
        private int modelType;
    }
}
