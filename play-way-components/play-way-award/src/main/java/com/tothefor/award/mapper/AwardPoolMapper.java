package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.award.entity.AwardPool;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 奖池 Mapper，查询与变更统一以 business_code + pool_code 定位奖池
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
     * 按业务编码、名称/编码关键字与状态筛选奖池
     *
     * @param businessCode 业务编码
     * @param keyword      奖池名称或编码关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     * @return 奖池列表
     */
    List<AwardPool> selectPoolsByCondition(@Param("businessCode") String businessCode,
                                           @Param("keyword") String keyword,
                                           @Param("status") Integer status);
}
