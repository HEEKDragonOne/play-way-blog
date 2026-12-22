package com.tothefor.blog.util;

import com.tothefor.core.BizRuntimeException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

/** 图片文件安全校验器（前后台上传共用） */
public final class ImageFileValidator {

    /** 默认大小上限 5MB */
    public static final long DEFAULT_MAX_SIZE = 5L * 1024 * 1024;

    /** 头像大小上限 2MB（头像无需更大） */
    public static final long AVATAR_MAX_SIZE = 2L * 1024 * 1024;

    /** 允许的扩展名（规范化后）：不支持 GIF（多帧、易夹带，且重编码会丢动画） */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "png", "webp");

    /** 读取的文件头字节数（PNG 签名 8 字节，WEBP 需 12 字节） */
    private static final int HEADER_LEN = 12;

    private ImageFileValidator() {
    }

    /** 由已校验的安全后缀映射 MIME，避免信任客户端上报的 Content-Type */
    public static String mimeOf(String ext) {
        return switch (ext) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
    }

    /**
     * 校验图片，使用默认 5MB 上限。
     *
     * @param file 上传文件
     * @return 规范化后缀（不含点），如 jpg / png / webp
     */
    public static String validate(MultipartFile file) {
        return validate(file, DEFAULT_MAX_SIZE);
    }

    /**
     * 校验图片，使用自定义大小上限。
     *
     * @param file    上传文件
     * @param maxSize 大小上限（字节）
     * @return 规范化后缀（不含点）
     */
    public static String validate(MultipartFile file, long maxSize) {
        if (file == null || file.isEmpty()) {
            throw new BizRuntimeException("文件为空");
        }
        if (file.getSize() > maxSize) {
            throw new BizRuntimeException("图片大小不能超过 " + (maxSize / 1024 / 1024) + "MB");
        }

        // 1) 扩展名白名单（仅取最后一段，忽略路径与大小写）
        String ext = extensionOf(file.getOriginalFilename());
        if (ext == null || !ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BizRuntimeException("仅支持 JPG、PNG、WebP 格式的图片");
        }

        // 2) 魔数判定真实类型（不信任 Content-Type 与扩展名）
        byte[] head = readHeader(file);
        String magicType = detectTypeByMagic(head);
        if (magicType == null) {
            throw new BizRuntimeException("文件内容不是有效的图片，已拒绝上传");
        }

        // 3) 扩展名必须与魔数一致：防止 shell.jsp 改名 shell.png 绕过
        if (!ext.equals(magicType)) {
            throw new BizRuntimeException("图片格式与文件内容不一致，已拒绝上传");
        }
        return magicType;
    }

    /** 从原始文件名取小写扩展名并做别名归一化（jpeg -> jpg） */
    private static String extensionOf(String originalFilename) {
        if (originalFilename == null) {
            return null;
        }
        String name = originalFilename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return null;
        }
        String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        return "jpeg".equals(ext) ? "jpg" : ext;
    }

    /** 读取文件头（最多 HEADER_LEN 字节），读不满按实际长度返回 */
    private static byte[] readHeader(MultipartFile file) {
        byte[] head = new byte[HEADER_LEN];
        try (InputStream in = file.getInputStream()) {
            int total = 0;
            while (total < HEADER_LEN) {
                int n = in.read(head, total, HEADER_LEN - total);
                if (n < 0) {
                    break;
                }
                total += n;
            }
            if (total < HEADER_LEN) {
                byte[] actual = new byte[total];
                System.arraycopy(head, 0, actual, 0, total);
                return actual;
            }
            return head;
        } catch (IOException e) {
            throw new BizRuntimeException("读取图片失败，请重试");
        }
    }

    /**
     * 魔数识别真实图片类型。
     *
     * @return jpg / png / webp，非图片（含 GIF）返回 null
     */
    private static String detectTypeByMagic(byte[] h) {
        if (h.length < 3) {
            return null;
        }
        // JPEG: FF D8 FF
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "png";
        }
        // GIF 已不支持：动态图重编码会丢帧，且是常见动图夹带载体，直接拒绝。
        // WEBP: "RIFF" .... "WEBP"
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
