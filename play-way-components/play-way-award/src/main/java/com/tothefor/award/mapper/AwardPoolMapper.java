package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.award.entity.AwardPool;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 奖池 Mapper，提供奖池编码与业务维度的查询
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardPoolMapper extends BaseMapper<AwardPool> {

    /**
     * 按业务编码与奖池编码查询奖池，编码在业务内唯一
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 匹配的奖池，不存在时返回 null
     */
    AwardPool selectByCode(@Param("businessCode") String businessCode, @Param("poolCode") String poolCode);

    /**
     * 查询业务下的全部启用奖池
     *
     * @param businessCode 业务编码
     * @return 奖池列表，无数据时返回空列表
     */
    List<AwardPool> selectByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 查询业务下的全部奖池（含已禁用），供后台管理展示
     *
     * @param businessCode 业务编码
     * @return 奖池列表，无数据时返回空列表
     */
    List<AwardPool> selectAllByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 清空奖池有效期（updateById 默认忽略 null 字段，需显式置空）
     *
     * @param poolId 奖池 id
     * @return 受影响行数
     */
    int clearTime(@Param("poolId") Long poolId);
}
