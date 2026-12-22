package com.tothefor.blog.controller.admin;

import com.tothefor.blog.util.ImageFileValidator;
import com.tothefor.blog.util.ImageReencoder;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.storage.service.StorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/** 文件存储接口（后台专用）：接收上传的文件（文章封面图、头像、正文图片等）， 经统一的 StorageService（S3 协议）存储到对象存储 */
@RestController
@RequestMapping("/api/storage")
public class StorageController {

    /** 存储服务未配置端点时 Bean 不存在，允许为 null */
    @Autowired(required = false)
    private StorageService storageService;

    /**
     * 上传单个文件。
     *
     * @param file 前端表单字段名 file
     * @return 成功时 data 含 objectKey、url、name
     */
    @PostMapping("/upload")
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) {
        if (storageService == null) {
            throw new BizRuntimeException("存储服务未启用，请配置 playway.storage.endpoint 及对应密钥与桶");
        }
        // 第一层：魔数判定真实图片类型，拒绝伪装成图片的脚本/木马、SVG 与超限文件。
        // 原始文件名不可信，仅用校验后的安全后缀参与 objectKey 生成。
        String ext = ImageFileValidator.validate(file);
        try {
            // 第二层：重编码。解码成像素再重写，物理清除「图片头 + 尾部后门」的夹带字节。
            // WebP 会被重写为 png，因此后缀与 MIME 都以重编码结果为准。
            byte[] raw = file.getBytes();
            ImageReencoder.Result encoded = ImageReencoder.reencode(raw, ext);
            String safeName = "image." + encoded.ext();
            String objectKey = storageService.upload(
                    new ByteArrayInputStream(encoded.bytes()), encoded.bytes().length,
                    encoded.mimeType(), safeName);
            Map<String, String> data = new HashMap<>(8);
            data.put("objectKey", objectKey);
            data.put("url", storageService.generateUrl(objectKey));
            data.put("name", file.getOriginalFilename());
            return data;
        } catch (BizRuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new BizRuntimeException("上传失败：" + e.getMessage());
        }
    }

    /**
     * 根据 objectKey 换取可访问 URL（公开读直链或私有桶预签名链接）。
     *
     * @param objectKey 对象键
     * @return data 为可访问 URL
     */
    @GetMapping("/url")
    public String url(@RequestParam String objectKey) {
        if (storageService == null) {
            throw new BizRuntimeException("存储服务未启用，请配置 playway.storage.endpoint 及对应密钥与桶");
        }
        // 返回裸 String，由全局 ResponseBodyAdvice 统一包裹（String 走特殊序列化分支）
        return storageService.generateUrl(objectKey);
    }
}
