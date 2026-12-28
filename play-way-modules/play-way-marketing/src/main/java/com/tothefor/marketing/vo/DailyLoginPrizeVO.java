package com.tothefor.marketing.vo;

import lombok.Data;

import java.io.Serializable;

/** 前台每日登录奖励结果 */
@Data
public class DailyLoginPrizeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否中奖（非谢谢参与） */
    private boolean won;

    /** 奖品名称 */
    private String prizeName;

    /** 本次发放数量 */
    private Long prizeValue;

    /** 是否需要用户手动领取 */
    private boolean needReceive;

    /** 提示文案 */
    private String message;

    /** 本次触发等级升级及其升级奖励的提示文案，未升级时为 null */
    private String upgradeMessage;
}
