package com.tothefor.goods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 道具获取/消耗记录实体 */
@Data
@TableName("pw_goods_record")
public class GoodsRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务编码 */
    private String businessCode;

    /** 奖品编码 */
    private String goodsCode;

    /** 用户ID */
    private String userId;

    /** 变动类型：ACQUIRE-获取 */
    private GoodsChangeTypeEnum changeType;

    /** 变动数量 */
    private Integer quantity;

    /** 来源/去向 */
    private String source;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;
}
