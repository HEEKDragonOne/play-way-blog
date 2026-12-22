package com.tothefor.storage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 对象存储统一配置，前缀 playway.storage */
@Data
@ConfigurationProperties(prefix = "playway.storage")
public class StorageProperties {

    /** 供应商标识：minio / aliyun / tencent / huawei / aws，仅用于日志与监控打点 */
    private String provider = "minio";

    /** S3 兼容端点，如 http://minio:9000 / https://oss-cn-hangzhou.aliyuncs.com */
    private String endpoint;

    /** 桶所在区域：MinIO 占位 us-east-1；云厂商填真实 region（参与 SigV4 签名） */
    private String region = "us-east-1";

    /** 访问密钥（云厂商为账号级 AK，非桶级） */
    private String accessKey;

    /** 秘密密钥 */
    private String secretKey;

    /** 存储桶名，默认 blog */
    private String bucket = "blog";

    /** 路径风格：MinIO 自建必须 true（endpoint/bucket/key）；云厂商通常 false（bucket.endpoint/key） */
    private boolean pathStyle = true;

    /** 预签名 URL 有效期（秒），按最小够用原则，默认 10 分钟 */
    private int presignExpireSeconds = 600;

    /** 是否自动把桶设为匿名可读（等价 mc anonymous set download），便于 nginx /files/ 反代直取图 */
    private boolean publicRead = true;

    /** 对外访问路径前缀，配合 nginx /files/ 反代；公开读场景上传接口返回 prefix + objectKey */
    private String publicUrlPrefix = "/files";

    /**
     * 对外访问域名（站点 nginx 的域名或 IP:端口），用于生成绝对图片 URL。
     * 配置后 generateUrl 返回 host + publicUrlPrefix + objectKey，前端拿到即可直接显示，
     * 无需任何代理配置；留空则回退相对路径，由 nginx /files/ 同域反代。
     */
    private String publicHost;
}
