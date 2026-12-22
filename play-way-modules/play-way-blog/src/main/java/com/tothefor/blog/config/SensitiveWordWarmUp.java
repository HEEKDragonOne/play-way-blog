package com.tothefor.blog.config;

import com.tothefor.blog.service.SensitiveWordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 敏感词词库预热：应用启动后从业务数据库加载黑/白名单到检测引擎 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class SensitiveWordWarmUp {

    private final SensitiveWordService wordService;

    /**
     * 启动完成后加载一次词库，避免首次检测时才构建 DFA 造成卡顿。
     */
    @Bean
    public ApplicationRunner sensitiveWordWarmUpRunner() {
        return args -> {
            try {
                wordService.reloadEngine();
                log.info("[敏感词] 词库预热完成");
            } catch (Exception e) {
                // 预热失败不阻断启动（如表未建），引擎会在首次检测时用内置词库兜底
                log.warn("[敏感词] 词库预热失败，将使用内置词库", e);
            }
        };
    }
}
