package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.vo.AwardRuleOptionVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 奖池规则 Mapper */
public interface AwardRuleMapper extends BaseMapper<AwardRule> {

    /**
     * 按业务编码与规则编码查询奖池规则
     *
     * @param businessCode 业务编码
     * @param ruleCode     奖池规则编码
     */
    AwardRule selectByRuleCode(@Param("businessCode") String businessCode, @Param("ruleCode") String ruleCode);

    /**
     * 查询某奖池下的全部规则
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     */
    List<AwardRule> selectByPoolCode(@Param("businessCode") String businessCode,
                                     @Param("poolCode") String poolCode);

    /** 统计业务下引用指定奖品编码的启用规则数量 */
    long countByGoodsCode(@Param("businessCode") String businessCode, @Param("goodsCode") String goodsCode);

    /** 按业务编码 + 奖池编码 + 规则编码更新用户规则，显式写入限制/保底列 */
    int updateRule(@Param("businessCode") String businessCode,
                   @Param("poolCode") String poolCode,
                   @Param("ruleCode") String ruleCode,
                   @Param("probability") BigDecimal probability,
                   @Param("stock") Integer stock,
                   @Param("remainStock") Integer remainStock,
                   @Param("limitScope") String limitScope,
                   @Param("limitPeriod") String limitPeriod,
                   @Param("limitCount") Integer limitCount,
                   @Param("guaranteeScope") String guaranteeScope,
                   @Param("guaranteeCount") Integer guaranteeCount,
                   @Param("sendQuantity") Integer sendQuantity,
                   @Param("needReceive") Integer needReceive,
                   @Param("status") Integer status,
                   @Param("now") LocalDateTime now);

    /** 原子扣减剩余库存，无限库存不扣减 */
    int decreaseStock(@Param("businessCode") String businessCode,
                      @Param("poolCode") String poolCode,
                      @Param("ruleCode") String ruleCode,
                      @Param("count") int count);

    /** 按业务编码 + 奖池编码 + 规则编码删除单条规则 */
    int deleteByCode(@Param("businessCode") String businessCode,
                     @Param("poolCode") String poolCode,
                     @Param("ruleCode") String ruleCode);

    /**
     * 删除指定奖池下的全部规则
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     */
    int deleteByPoolCode(@Param("businessCode") String businessCode, @Param("poolCode") String poolCode);

    /**
     * 按关键字搜索可用于等级奖励的奖池规则
     *
     * @param businessCode 业务编码
     * @param keyword      奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit        最多返回条数
     */
    List<AwardRuleOptionVO> searchOptions(@Param("businessCode") String businessCode,
                                          @Param("keyword") String keyword,
                                          @Param("limit") int limit);
}
