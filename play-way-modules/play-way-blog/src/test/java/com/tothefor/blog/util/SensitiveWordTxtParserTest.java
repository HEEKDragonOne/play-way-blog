package com.tothefor.blog.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 敏感词 txt 导入：解码与去重解析测试 */
class SensitiveWordTxtParserTest {

    @Test
    @DisplayName("每行一词：去空行、去首尾空格、去重且保持顺序")
    void parseDedupAndTrim() {
        Set<String> words = SensitiveWordTxtParser.parseWords(" 赌博 \n诈骗\n\n赌博\t\n  广告  \n诈骗");
        assertEquals(3, words.size());
        assertTrue(words.contains("赌博"));
        assertTrue(words.contains("诈骗"));
        assertTrue(words.contains("广告"));
        assertFalse(words.contains(""));
        assertEquals("[赌博, 诈骗, 广告]", words.toString());
    }

    @Test
    @DisplayName("兼容 CRLF 换行")
    void parseCrLf() {
        assertEquals(2, SensitiveWordTxtParser.parseWords("甲\r\n乙\r\n").size());
    }

    @Test
    @DisplayName("UTF-8 BOM 被去掉")
    void decodeUtf8Bom() {
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = "敏感词".getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, all, 0, bom.length);
        System.arraycopy(body, 0, all, bom.length, body.length);
        String text = SensitiveWordTxtParser.decodeTxt(all);
        assertFalse(text.startsWith("\uFEFF"));
        assertEquals(1, SensitiveWordTxtParser.parseWords(text).size());
        assertTrue(SensitiveWordTxtParser.parseWords(text).contains("敏感词"));
    }

    @Test
    @DisplayName("GBK 编码可正常解码")
    void decodeGbk() throws Exception {
        byte[] bytes = "中文敏感词".getBytes("GBK");
        assertEquals("中文敏感词", SensitiveWordTxtParser.decodeTxt(bytes));
    }
}
