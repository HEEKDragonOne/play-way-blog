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

    private AwardConstants() {
    }
}
