package com.tothefor.jev.service;

/** 内容合规审核服务（基于 AgentScope JEV 决策） */
public interface ContentModerationService {

    /**
     * 判断一段文本是否合规。
     *
     * @param text 待审核文本
     * @return 审核结果（合规/不合规/需人工复核）
     */
    ModerationResult moderate(String text);

    /**
     * 判断一段文本是否合规，可附加业务上下文（如文章标题、用户昵称），
     * 帮助 JEV 更准确地理解语境。
     *
     * @param text    待审核文本
     * @param context 业务上下文，可为 null
     * @return 审核结果
     */
    ModerationResult moderate(String text, String context);
}
