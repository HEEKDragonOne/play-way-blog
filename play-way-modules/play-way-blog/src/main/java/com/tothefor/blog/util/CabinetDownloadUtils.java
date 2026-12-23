package com.tothefor.blog.util;

import com.tothefor.blog.service.FileCabinetService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/** 文件柜下载响应统一处理：安全 MIME、防嗅探与附件头 */
public final class CabinetDownloadUtils {

    /** 可能被浏览器当作活动内容执行的类型，一律降级为二进制附件 */
    private static final Set<String> UNSAFE_MIME_TYPES = Set.of(
            "text/html",
            "application/xhtml+xml",
            "image/svg+xml",
            "application/javascript",
            "text/javascript",
            "application/x-shockwave-flash"
    );

    private CabinetDownloadUtils() {
    }

    /** 写出附件流，调用方需在流传输异常时按需返还取件额度 */
    public static void writeAttachment(HttpServletResponse response,
                                       FileCabinetService.CabinetFile file) throws IOException {
        String title = StringUtils.hasText(file.title()) ? file.title() : "file";
        String filename = URLEncoder.encode(title, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType(safeContentType(file.mimeType()));
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + filename);
        response.setHeader("X-Content-Type-Options", "nosniff");
        if (file.fileSize() != null && file.fileSize() >= 0) {
            response.setContentLengthLong(file.fileSize());
        }
        try (InputStream in = file.inputStream()) {
            in.transferTo(response.getOutputStream());
        }
    }

    /** 归一化并过滤危险 MIME；始终带 charset 的参数需剥离后再比对 */
    public static String safeContentType(String mimeType) {
        if (!StringUtils.hasText(mimeType)) {
            return "application/octet-stream";
        }
        String normalized = mimeType.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || UNSAFE_MIME_TYPES.contains(normalized)) {
            return "application/octet-stream";
        }
        return normalized;
    }
}
