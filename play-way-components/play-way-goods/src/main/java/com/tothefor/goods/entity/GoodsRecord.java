package com.tothefor.goods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 道具获取/消耗记录实体，对应数据库表 pw_goods_record。
 * 每个用户每一次道具变动记一行：ACQUIRE 表示获取（即发放），CONSUME 表示消耗；
 * 以奖品编码 goods_code 关联奖品定义，使用自增主键。
 * 数据库实体不标注 @AutoMapper，由 BO/VO 承担转换声明。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Data
@TableName("pw_goods_record")
public class GoodsRecord implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码（归属项目，必填） */
    private String businessCode;

    /** 奖品编码（对应 pw_goods.goods_code，必填） */
    private String goodsCode;

    /** 用户ID */
    private String userId;

    /** 变动类型：ACQUIRE-获取（发放），CONSUME-消耗 */
    private GoodsChangeTypeEnum changeType;

    /** 变动数量（正整数，方向由 change_type 决定） */
    private Integer quantity;

    /** 来源/去向，由调用方传入的原始字符串，最长 128 字符 */
    private String source;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;
}
