package com.tothefor.storage.service.impl;

import com.tothefor.storage.config.StorageProperties;
import com.tothefor.storage.service.StorageService;
import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutBucketPolicyRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/** 基于 AWS SDK v2 的统一对象存储实现（S3 协议） */
@Slf4j
public class S3StorageService implements StorageService {

    /** 日期目录格式：年/月 */
    private static final DateTimeFormatter DATE_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    /** 合法扩展名：1~10 位字母或数字 */
    private static final String VALID_EXTENSION_REGEX = "[a-z0-9]{1,10}";

    /** 默认对象键模块前缀 */
    private static final String DEFAULT_MODULE = "article";

    /**
     * 匿名读桶策略：仅公开文章与头像等静态资源前缀（article/*），不含 ListBucket；
     * 文件柜对象位于 cabinet/*，无法匿名直读，必须凭口令经后端代理下载。
     */
    private static final String PUBLIC_READ_POLICY_TEMPLATE =
            "{\"Version\":\"2012-10-17\",\"Statement\":[{"
                    + "\"Effect\":\"Allow\",\"Principal\":{\"AWS\":[\"*\"]},"
                    + "\"Action\":[\"s3:GetObject\"],"
                    + "\"Resource\":[\"arn:aws:s3:::%s/article/*\"]}]}";

    private final S3Client client;

    private final S3Presigner presigner;

    private final StorageProperties properties;

    public S3StorageService(S3Client client, S3Presigner presigner, StorageProperties properties) {
        this.client = client;
        this.presigner = presigner;
        this.properties = properties;
        ensureBucket();
    }

    /**
     * 确保 bucket 存在，不存在则创建。失败仅告警，不阻断启动。
     */
    private void ensureBucket() {
        String bucket = properties.getBucket();
        // 1) 探测桶是否存在：用 headBucket（只需目标桶权限），而非 listBuckets（需列举全部桶权限，
        //    MinIO 子账号与多数云厂商 RAM 账号通常没有，会误报 403）。
        boolean exists;
        try {
            client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            exists = true;
        } catch (NoSuchBucketException e) {
            exists = false;
        } catch (Exception e) {
            // 无法判定时按已存在处理，交由上传/下载实际请求暴露真实问题，避免误建桶。
            exists = true;
            log.debug("S3 headBucket [{}] inconclusive: {}", bucket, e.getMessage());
        }

        // 2) 桶不存在才创建；失败仅告警，不阻断启动（可能由运维预置或权限受限）。
        if (!exists) {
            try {
                client.createBucket(request -> request.bucket(bucket));
                log.info("S3 bucket [{}] not exist, created automatically.", bucket);
            } catch (Exception e) {
                log.warn("S3 create bucket [{}] failed: {}", bucket, e.getMessage());
            }
        }

        // 3) 公开读策略单独处理：即使无创建权限，也尽量保证已有桶可被 /files/ 匿名读取。
        if (properties.isPublicRead()) {
            try {
                String policy = String.format(PUBLIC_READ_POLICY_TEMPLATE, bucket);
                client.putBucketPolicy(PutBucketPolicyRequest.builder()
                        .bucket(bucket)
                        .policy(policy)
                        .build());
                log.info("S3 bucket [{}] public-read policy applied.", bucket);
            } catch (Exception e) {
                // 部分云厂商 RAM 账号无 PutBucketPolicy 权限，桶策略由控制台预置即可。
                log.warn("S3 apply public-read policy for bucket [{}] failed: {}", bucket, e.getMessage());
            }
        }

        log.info("Storage initialized: provider={}, endpoint={}, region={}, bucket={}, pathStyle={}",
                properties.getProvider(), properties.getEndpoint(),
                properties.getRegion(), bucket, properties.isPathStyle());
    }

    @Override
    public String upload(InputStream inputStream, long size, String contentType, String originalFilename) {
        return upload(inputStream, size, contentType, originalFilename, DEFAULT_MODULE);
    }

    @Override
    public String upload(InputStream inputStream, long size, String contentType,
                         String originalFilename, String module) {
        String objectKey = buildObjectKey(originalFilename, module);
        try {
            PutObjectRequest.Builder builder = PutObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey);
            if (contentType != null && !contentType.trim().isEmpty()) {
                builder.contentType(contentType);
            }
            // 流式上传：按流读取，避免整份读入内存；size<0 时 AWS SDK 按未知长度处理。
            RequestBody body = size >= 0
                    ? RequestBody.fromInputStream(inputStream, size)
                    : RequestBody.fromInputStream(inputStream, (long) inputStream.available());
            client.putObject(builder.build(), body);
            log.debug("Storage upload success: {} ({} bytes)", objectKey, size);
            return objectKey;
        } catch (Exception e) {
            throw new RuntimeException("Storage upload failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("Storage delete failed: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean exists(String objectKey) {
        try {
            HeadObjectResponse ignored = client.headObject(HeadObjectRequest.builder()
                    .bucket(properties.getBucket())
                    .key(objectKey)
                    .build());
            return ignored != null;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            log.warn("Storage exists object [{}] failed: {}", objectKey, e.getMessage());
            return false;
        }
    }

    @Override
    public InputStream download(String objectKey) {
        return client.getObject(GetObjectRequest.builder()
                .bucket(properties.getBucket())
                .key(objectKey)
                .build());
    }

    @Override
    public String generateUrl(String objectKey) {
        if (objectKey == null || objectKey.trim().isEmpty()) {
            return "";
        }
        if (properties.isPublicRead()) {
            String path = normalizePrefix(properties.getPublicUrlPrefix()) + objectKey;
            // 配了对外域名则生成绝对 URL（前端拿到即可直接访问，无需任何代理配置）；
            // 未配则回退相对路径，由 nginx /files/ 同域反代（历史行为兼容）。
            String host = properties.getPublicHost();
            return (host == null || host.trim().isEmpty()) ? path : normalizeHost(host) + path;
        }
        // 私有桶：短期预签名 GET URL。
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(properties.getPresignExpireSeconds()))
                .getObjectRequest(GetObjectRequest.builder()
                        .bucket(properties.getBucket())
                        .key(objectKey)
                        .build())
                .build();
        return presigner.presignGetObject(presignRequest).url().toString();
    }

    /** 规范化对外域名：补全协议、去尾部斜杠 */
    private String normalizeHost(String host) {
        String normalized = host.trim().replaceAll("/+$", "");
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "http://" + normalized;
        }
        return normalized;
    }

    /**
     * 生成对象键：{@code <module>/yyyy/MM/<uuid>.<ext>}。
     * 模块前缀与扩展名均做白名单校验，避免原始文件名或调用方参数中的路径字符进入 objectKey。
     */
    private String buildObjectKey(String originalFilename, String module) {
        String safeModule = DEFAULT_MODULE;
        if (module != null) {
            String candidate = module.trim().toLowerCase(Locale.ROOT);
            if (candidate.matches("[a-z0-9_-]{1,32}")) {
                safeModule = candidate;
            }
        }
        String datePath = LocalDate.now().format(DATE_DIR);
        return safeModule + "/" + datePath + "/"
                + UUID.randomUUID().toString().replace("-", "")
                + extractExtension(originalFilename);
    }

    /**
     * 从原始文件名提取扩展名，非法字符一律丢弃。
     */
    private String extractExtension(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            return "";
        }
        String ext = originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
        return ext.matches(VALID_EXTENSION_REGEX) ? "." + ext : "";
    }

    /**
     * 规范化访问前缀：去尾部斜杠、补头部斜杠，空值回退到 /files/。
     */
    private String normalizePrefix(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) {
            return "/files/";
        }
        String normalized = prefix.trim().replaceAll("/+$", "");
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        return normalized + "/";
    }
}
