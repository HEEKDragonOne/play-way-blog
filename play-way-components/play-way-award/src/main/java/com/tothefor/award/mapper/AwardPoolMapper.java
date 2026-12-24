package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.award.entity.AwardPool;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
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

    /**
     * 按业务编码 + 奖池编码 + 主键更新奖池配置，显式写入起止时间（可置空）
     */
    int updatePool(@Param("businessCode") String businessCode,
                   @Param("poolCode") String poolCode,
                   @Param("poolId") Long poolId,
                   @Param("poolName") String poolName,
                   @Param("startTime") LocalDateTime startTime,
                   @Param("endTime") LocalDateTime endTime,
                   @Param("status") Integer status,
                   @Param("now") LocalDateTime now);

    /**
     * 按业务编码 + 奖池编码 + 主键更新奖池状态
     */
    int updateStatus(@Param("businessCode") String businessCode,
                     @Param("poolCode") String poolCode,
                     @Param("poolId") Long poolId,
                     @Param("status") Integer status,
                     @Param("now") LocalDateTime now);

    /**
     * 清空奖池有效期（带业务编码与奖池编码限定）
     */
    int clearTime(@Param("businessCode") String businessCode,
                  @Param("poolCode") String poolCode,
                  @Param("poolId") Long poolId);

    /**
     * 按业务编码 + 奖池编码 + 主键删除奖池
     */
    int deletePool(@Param("businessCode") String businessCode,
                   @Param("poolCode") String poolCode,
                   @Param("poolId") Long poolId);
}
