package com.tothefor.sensitive.core;

import com.github.houbb.sensitive.word.bs.SensitiveWordBs;
import com.github.houbb.sensitive.word.support.allow.WordAllows;
import com.github.houbb.sensitive.word.support.deny.WordDenys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/** 敏感词检测引擎（通用能力封装） */
@Slf4j
@Component
public class SensitiveWordEngine {

    /** 当前生效的检测器，volatile 保证 reload 后其他线程立即可见 */
    private volatile SensitiveWordBs wordBs;

    /**
     * 用给定的黑/白名单词库重建检测器并整体替换，实时生效无需重启。
     *
     * @param blackWords 黑名单（敏感词），作为 deny 词库
     * @param whiteWords 白名单（豁免词），作为 allow 词库
     */
    public synchronized void reload(List<String> blackWords, List<String> whiteWords) {
        List<String> black = blackWords == null ? List.of() : blackWords;
        List<String> white = whiteWords == null ? List.of() : whiteWords;
        SensitiveWordBs fresh = build(black, white);
        SensitiveWordBs old = this.wordBs;
        this.wordBs = fresh;
        if (old != null) {
            try {
                old.destroy();
            } catch (Exception e) {
                log.warn("[敏感词] 释放旧引擎资源异常", e);
            }
        }
        log.info("[敏感词] 词库已刷新，黑名单 {} 个，白名单 {} 个", black.size(), white.size());
    }

    /**
     * 构建检测器：内置词库 + 外部注入的黑/白名单。
     */
    private SensitiveWordBs build(List<String> blackWords, List<String> whiteWords) {
        return SensitiveWordBs.newInstance()
                .wordDeny(WordDenys.chains(WordDenys.defaults(), () -> blackWords))
                .wordAllow(WordAllows.chains(WordAllows.defaults(), () -> whiteWords))
                .ignoreCase(true)
                .ignoreWidth(true)
                .ignoreNumStyle(true)
                .ignoreChineseStyle(true)
                .ignoreEnglishStyle(true)
                .ignoreRepeat(true)
                .init();
    }

    /**
     * 文本是否命中敏感词。
     */
    public boolean contains(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return ensure().contains(text);
    }

    /**
     * 返回文本中命中的所有敏感词。
     */
    public List<String> findAll(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        return ensure().findAll(text);
    }

    /**
     * 返回文本中命中的第一个敏感词，未命中返回 null。
     */
    public String findFirst(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        return ensure().findFirst(text);
    }

    /**
     * 用 {@code *} 替换文本中的敏感词，返回脱敏后的文本。
     */
    public String replace(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return ensure().replace(text);
    }

    /**
     * 确保引擎已初始化（防御性兜底，正常由业务模块启动时调用 reload 完成）。
     */
    private SensitiveWordBs ensure() {
        SensitiveWordBs bs = this.wordBs;
        if (bs == null) {
            synchronized (this) {
                if (this.wordBs == null) {
                    // 未注入词库时，仅使用内置默认词库构建，避免 NPE
                    this.wordBs = build(List.of(), List.of());
                }
                bs = this.wordBs;
            }
        }
        return bs;
    }
}
