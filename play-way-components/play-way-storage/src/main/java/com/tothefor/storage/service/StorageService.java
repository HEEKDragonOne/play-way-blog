package com.tothefor.storage.service;

import java.io.InputStream;

/** 对象存储服务抽象，基于 S3 协议屏蔽底层实现差异 （MinIO、阿里云 OSS、腾讯云 COS、华为云 OBS、AWS S3） */
public interface StorageService {

    /**
     * 上传文件到对象存储。
     *
     * @param inputStream      文件输入流
     * @param size             文件大小（字节），未知时传 -1
     * @param contentType      文件 MIME 类型，可为 null
     * @param originalFilename 原始文件名（仅用于推断扩展名），可为 null
     * @return 对象键 objectKey，如 {@code article/2026/01/8f3c2a1e9b7d4c6ea2f15d0e9b7c4a21.jpg}，
     *         不含桶名、域名、访问前缀和签名，由业务表直接存储
     */
    String upload(InputStream inputStream, long size, String contentType, String originalFilename);

    /**
     * 删除对象。
     *
     * @param objectKey 对象键（不含桶名，如 article/2026/01/xxx.jpg）
     */
    void delete(String objectKey);

    /**
     * 判断对象是否存在。
     *
     * @param objectKey 对象键
     * @return 存在返回 true，不存在或读取失败返回 false
     */
    boolean exists(String objectKey);

    /**
     * 生成对象的可访问 URL。
     *
     * @param objectKey 对象键
     * @return 可访问 URL
     */
    String generateUrl(String objectKey);
}
