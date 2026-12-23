package com.tothefor.blog.util;

import org.springframework.util.StringUtils;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

/** 敏感词 txt 解析：按行拆词、去空白去重，兼容 UTF-8 BOM 与 GBK 编码 */
public final class SensitiveWordTxtParser {

    private SensitiveWordTxtParser() {
    }

    /** 按行解析 txt 内容，去空白、去空行、去重（保持首次出现顺序）。 */
    public static Set<String> parseWords(String text) {
        Set<String> words = new LinkedHashSet<>();
        if (!StringUtils.hasText(text)) {
            return words;
        }
        for (String line : text.split("\\r?\\n")) {
            String word = line.trim();
            if (StringUtils.hasText(word)) {
                words.add(word);
            }
        }
        return words;
    }

    /** 按 UTF-8 / GBK 解码文件内容，兼容带 BOM 的文件。 */
    public static String decodeTxt(byte[] bytes) {
        int offset = 0;
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        String utf8 = new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_8);
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset));
            return utf8;
        } catch (CharacterCodingException e) {
            return new String(bytes, offset, bytes.length - offset, Charset.forName("GBK"));
        }
    }
}
