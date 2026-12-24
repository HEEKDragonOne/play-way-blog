package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.vo.AwardRuleOptionVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 奖池规则 Mapper，查询与变更统一以 business_code + pool_code + rule_code 定位规则
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardRuleMapper extends BaseMapper<AwardRule> {

    /**
     * 查询业务下启用的奖池规则
     *
     * @param businessCode 业务编码
     * @return 规则列表，无数据时返回空列表
     */
    List<AwardRule> selectByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码与规则编码查询奖池规则
     *
     * @param businessCode 业务编码
     * @param ruleCode    奖池规则编码
     * @return 匹配的规则，不存在时返回 null
     */
    AwardRule selectByRuleCode(@Param("businessCode") String businessCode, @Param("ruleCode") String ruleCode);

    /**
     * 查询某奖池下的全部规则（含兜底项，不限状态与库存），用于概率总和校验与管理展示
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 规则列表，无数据时返回空列表
     */
    List<AwardRule> selectByPoolCode(@Param("businessCode") String businessCode,
                                     @Param("poolCode") String poolCode);

    /**
     * 查询某奖池下启用且有库存的规则，作为发奖候选
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 候选规则列表，无数据时返回空列表
     */
    List<AwardRule> selectPoolByPoolCode(@Param("businessCode") String businessCode,
                                         @Param("poolCode") String poolCode);

    /**
     * 统计业务下引用指定奖品编码的启用规则数量（用于删除道具前的引用校验）
     */
    long countByGoodsCode(@Param("businessCode") String businessCode, @Param("goodsCode") String goodsCode);

    /**
     * 按业务编码 + 奖池编码 + 规则编码 + 主键更新用户规则，显式写入限制/保底列（支持置空）
     */
    int updateRule(@Param("businessCode") String businessCode,
                   @Param("poolCode") String poolCode,
                   @Param("ruleCode") String ruleCode,
                   @Param("ruleId") Long ruleId,
                   @Param("probability") BigDecimal probability,
                   @Param("stock") Integer stock,
                   @Param("remainStock") Integer remainStock,
                   @Param("limitScope") String limitScope,
                   @Param("limitPeriod") String limitPeriod,
                   @Param("limitCount") Integer limitCount,
                   @Param("guaranteeScope") String guaranteeScope,
                   @Param("guaranteeCount") Integer guaranteeCount,
                   @Param("needReceive") Integer needReceive,
                   @Param("status") Integer status,
                   @Param("now") LocalDateTime now);

    /**
     * 原子扣减剩余库存，无限库存（-1）不扣减；带业务/奖池/规则编码防止跨组件误操作
     *
     * @return 受影响行数，为 0 表示库存不足或该规则无匹配记录
     */
    int decreaseStock(@Param("businessCode") String businessCode,
                      @Param("poolCode") String poolCode,
                      @Param("ruleCode") String ruleCode,
                      @Param("ruleId") Long ruleId,
                      @Param("count") int count);

    /**
     * 原子补回剩余库存，用于发奖回滚，无限库存（-1）不补回；带业务/奖池/规则编码
     *
     * @return 受影响行数，为 0 表示补回失败或该规则无匹配记录
     */
    int returnStock(@Param("businessCode") String businessCode,
                    @Param("poolCode") String poolCode,
                    @Param("ruleCode") String ruleCode,
                    @Param("ruleId") Long ruleId,
                    @Param("count") int count);

    /**
     * 按业务编码 + 奖池编码 + 规则编码 + 主键删除单条规则
     */
    int deleteByCode(@Param("businessCode") String businessCode,
                     @Param("poolCode") String poolCode,
                     @Param("ruleCode") String ruleCode,
                     @Param("ruleId") Long ruleId);

    /**
     * 删除指定奖池下的全部规则（删除奖池时级联清理）
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @return 受影响行数
     */
    int deleteByPoolCode(@Param("businessCode") String businessCode, @Param("poolCode") String poolCode);

    /**
     * 按关键字搜索可用于等级奖励的奖池规则（仅启用奖池下的启用用户规则，排除系统兜底）
     *
     * @param businessCode 业务编码
     * @param keyword      奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit        最多返回条数
     * @return 规则候选项列表
     */
    List<AwardRuleOptionVO> searchOptions(@Param("businessCode") String businessCode,
                                          @Param("keyword") String keyword,
                                          @Param("limit") int limit);
}
