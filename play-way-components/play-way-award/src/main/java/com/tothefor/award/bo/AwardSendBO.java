package com.tothefor.award.bo;

import lombok.Data;

import java.io.Serializable;

/**
 * 奖池发奖入参对象，统一按奖池概率发放，不支持指定奖品发放
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
public class AwardSendBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 业务编码 */
    private String businessCode;

    /** 奖池编码，必填 */
    private String poolCode;

    /** 用户 ID */
    private String userId;
}
