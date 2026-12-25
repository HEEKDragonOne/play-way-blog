package com.tothefor.goods.vo;

import com.tothefor.goods.entity.GoodsRecord;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 道具获取/消耗记录查询出参对象 */
@Data
@AutoMapper(target = GoodsRecord.class)
public class GoodsRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 自增主键 */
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
