package com.tothefor.award.constant;

import com.tothefor.goods.enums.GoodsTypeEnum;

/**
 * 奖池发奖模块系统级常量。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public final class AwardConstants {

    /**
     * 系统内置「谢谢参与」兜底规则保留的奖品编码，不对应 pw_goods 中的任何道具，无需配置
     */
    public static final String SYSTEM_THANKS_GOODS_CODE = "THANKS";

    /**
     * 系统内置「谢谢参与」奖品名称
     */
    public static final String SYSTEM_THANKS_PRIZE_NAME = "谢谢参与";

    /**
     * 系统内置「谢谢参与」奖品类型
     */
    public static final GoodsTypeEnum SYSTEM_THANKS_GOODS_TYPE = GoodsTypeEnum.THANKS;

    /**
     * 系统内置「谢谢参与」每次发放数量（仅占位，不发放实际权益）
     */
    public static final long SYSTEM_THANKS_SEND_QUANTITY = 1L;

    /**
     * 发奖记录默认来源编码：直接通过奖池发奖（非其他组件触发）
     */
    public static final String SOURCE_CODE_AWARD = "AWARD";

    /**
     * 发奖记录来源编码最大长度
     */
    public static final int SOURCE_CODE_MAX_LENGTH = 64;

    /**
     * 奖池规则远程搜索默认返回条数
     */
    public static final int RULE_OPTION_DEFAULT_LIMIT = 10;

    /**
     * 奖池规则远程搜索最大返回条数
     */
    public static final int RULE_OPTION_MAX_LIMIT = 50;

    private AwardConstants() {
    }
}
