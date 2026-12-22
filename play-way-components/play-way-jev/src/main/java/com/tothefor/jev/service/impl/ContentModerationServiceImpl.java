package com.tothefor.jev.service.impl;

import com.tothefor.jev.config.JevProperties;
import com.tothefor.jev.rule.TripleStateDecider;
import com.tothefor.jev.service.ContentModerationService;
import com.tothefor.jev.service.ModerationResult;
import io.agentscope.extensions.judge.jev.Answer;
import io.agentscope.extensions.judge.jev.JevClient;
import io.agentscope.extensions.judge.jev.NoulAnswer;
import io.agentscope.extensions.judge.jev.NoulQuestion;
import io.agentscope.extensions.judge.jev.SystemOneRequest;
import io.agentscope.extensions.judge.jev.SystemOneResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;

/** 基于 Laya（System One 协议）的纯模型三态内容合规审核 */
@Slf4j
@RequiredArgsConstructor
public class ContentModerationServiceImpl implements ContentModerationService {

    /** JEV/Laya 客户端；未启用或未配置 api-key 时为 null */
    private final JevClient jevClient;

    private final JevProperties properties;

    private static final String Q_GENERAL = "general";
    private static final String Q_AD = "ad";
    private static final String Q_FRAUD = "fraud";

    @Override
    public ModerationResult moderate(String text) {
        return moderate(text, null);
    }

    @Override
    public ModerationResult moderate(String text, String context) {
        if (!StringUtils.hasText(text)) {
            return ModerationResult.manual("空内容，无需审核判定");
        }
        if (jevClient == null) {
            return ModerationResult.manual("JEV 未启用或未配置 API Key，转人工审核");
        }

        try {
            // state 用 {"body": text} 结构，昵称拼在正文前联合判定
            Map<String, Object> state = new LinkedHashMap<>();
            String body = StringUtils.hasText(context) ? context + "\n" + text : text;
            state.put("body", body);

            // 三个 noul 问题一次请求发出，共享前向传播
            Map<String, io.agentscope.extensions.judge.jev.Question> questions = new LinkedHashMap<>();
            questions.put(Q_GENERAL, new NoulQuestion("这条评论违规吗？", null));
            questions.put(Q_AD, new NoulQuestion("这条评论是广告、推广或引流信息吗？", null));
            questions.put(Q_FRAUD, new NoulQuestion("这条评论是诈骗、赌博或非法交易信息吗？", null));

            SystemOneRequest request = SystemOneRequest.builder()
                    .state(state)
                    .questions(questions)
                    .build();

            SystemOneResult result = jevClient.systemOneBlocking(request);
            if (result == null || result.answers() == null) {
                return ModerationResult.manual("审核服务返回为空，转人工审核");
            }

            Map<String, Answer> answers = result.answers();
            double general = noulProb(answers, Q_GENERAL);
            double ad = noulProb(answers, Q_AD);
            double fraud = noulProb(answers, Q_FRAUD);
            // 综合违规风险取三题最大值：任一维度拿稳违规即视为高风险
            double risk = Math.max(general, Math.max(ad, fraud));

            double rejectHi = properties.getNoulRejectThreshold();
            double passLo = properties.getNoulPassThreshold();
            TripleStateDecider.Decision decision = TripleStateDecider.decide(risk, rejectHi, passLo);

            String stat = decision.name();
            log.info("[JEV] 评论自动审核 {}: general={}, ad={}, fraud={}", stat, general, ad, fraud);
            ModerationResult.Decision finalDecision = ModerationResult.Decision.valueOf(decision.name());
            return new ModerationResult(finalDecision, 1d - risk, risk,
                    stat + "(general=" + general + ",ad=" + ad + ",fraud=" + fraud + ")");
        } catch (Exception e) {
            log.warn("[JEV] 内容审核调用失败，转人工审核：{}", e.getMessage());
            return ModerationResult.manual("审核调用失败：" + e.getMessage());
        }
    }

    /** 从 answers 中取 noul 题的 P(true)；缺失或类型异常按 0 处理（保守：不触发违规） */
    private double noulProb(Map<String, Answer> answers, String key) {
        Answer a = answers.get(key);
        if (a instanceof NoulAnswer) {
            Double p = ((NoulAnswer) a).noul();
            return p == null ? 0d : p;
        }
        return 0d;
    }
}
