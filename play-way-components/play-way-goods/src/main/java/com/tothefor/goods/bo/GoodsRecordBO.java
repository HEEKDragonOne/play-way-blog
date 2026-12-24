package com.tothefor.goods.bo;

import com.tothefor.goods.entity.GoodsRecord;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;

/**
 * 道具获取/消耗记录入参对象，用于登记每个用户的道具变动。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@AutoMapper(target = GoodsRecord.class)
public class GoodsRecordBO implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 业务编码（归属项目，必填） */
    private String businessCode;

    /** 奖品编码（对应 pw_goods.goods_code），必填 */
    private String goodsCode;

    /** 用户ID，必填 */
    private String userId;

    /** 变动类型：ACQUIRE-获取（发放），CONSUME-消耗，必填 */
    private GoodsChangeTypeEnum changeType;

    /** 变动数量（正整数），必填 */
    private Integer quantity;

    /** 来源/去向，由调用方传入的原始字符串，最长 128 字符，必填 */
    private String source;

    /** 备注 */
    private String remark;
}
