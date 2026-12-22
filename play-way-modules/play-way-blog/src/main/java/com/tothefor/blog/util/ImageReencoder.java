package com.tothefor.blog.util;

import com.tothefor.core.BizRuntimeException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

/** 图片重编码器：防御「图片马」（合法图片头 + 尾部夹带脚本/后门字节） */
public final class ImageReencoder {

    private ImageReencoder() {
    }

    /**
     * 重编码结果。
     *
     * @param bytes    重编码后的干净字节
     * @param ext      最终落盘后缀（webp 会变为 png）
     * @param mimeType 与最终后缀匹配的 MIME
     */
    public record Result(byte[] bytes, String ext, String mimeType) {
    }

    /**
     * 把已通过魔数校验的图片字节重编码成干净图片。
     *
     * @param bytes        原始上传字节
     * @param detectedExt  {@link ImageFileValidator} 魔数判定的安全后缀（jpg/png/webp）
     * @return 重编码结果
     * @throws BizRuntimeException 解码失败或重编码后仍非合法图片时拒绝上传
     */
    public static Result reencode(byte[] bytes, String detectedExt) {
        if (bytes == null || bytes.length == 0) {
            throw new BizRuntimeException("图片内容为空，已拒绝上传");
        }

        BufferedImage image = decode(bytes);
        if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
            throw new BizRuntimeException("图片内容无效或损坏，已拒绝上传");
        }

        // 目标格式：WebP 无写出支持，统一转 PNG；其余保持原格式。
        String outExt = "webp".equals(detectedExt) ? "png" : detectedExt;
        String formatName = "jpg".equals(outExt) ? "jpg" : outExt;
        BufferedImage out = prepareCanvas(image, outExt);

        byte[] encoded = encode(out, formatName);
        if (encoded == null || encoded.length == 0) {
            throw new BizRuntimeException("图片处理失败，请重试");
        }

        // 二次防御：重编码产物必须仍是合法图片，且魔数识别出的类型与声明后缀一致。
        String magic = detectMagic(encoded);
        if (magic == null || !magic.equals(outExt)) {
            throw new BizRuntimeException("图片重编码校验失败，已拒绝上传");
        }
        return new Result(encoded, outExt, ImageFileValidator.mimeOf(outExt));
    }

    /** 用 ImageIO 完整解码；靠 SPI 注册的 TwelveMonkeys 插件支持 WebP */
    private static BufferedImage decode(byte[] bytes) {
        try (InputStream in = new ByteArrayInputStream(bytes);
             ImageInputStream imageIn = ImageIO.createImageInputStream(in)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageIn);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageIn, true, true);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * 准备绘制画布：JPG 不支持透明通道，含 alpha 的源图先铺白底，避免透明区域变黑。
     */
    private static BufferedImage prepareCanvas(BufferedImage src, String outExt) {
        boolean needOpaque = "jpg".equals(outExt) && src.getColorModel().hasAlpha();
        if (!needOpaque) {
            return src;
        }
        BufferedImage canvas = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(src, 0, 0, null);
        } finally {
            g.dispose();
        }
        return canvas;
    }

    /** 重新编码成目标格式，输出全新字节 */
    private static byte[] encode(BufferedImage image, String formatName) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            boolean ok = ImageIO.write(image, formatName, out);
            return ok ? out.toByteArray() : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** 对重编码产物再做一次魔数识别，确认确实是目标格式的合法图片 */
    private static String detectMagic(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "png";
        }
        return null;
    }
}
