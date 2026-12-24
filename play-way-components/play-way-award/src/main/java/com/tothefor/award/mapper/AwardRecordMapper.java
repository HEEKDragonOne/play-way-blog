package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.entity.AwardRecord;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 发奖记录 Mapper，所有统计与状态变更均以业务/来源/奖池/规则编码限定
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardRecordMapper extends BaseMapper<AwardRecord> {

    /**
     * 查询用户的发奖记录
     *
     * @param businessCode 业务编码
     * @param userId      用户 ID
     * @return 发奖记录列表
     */
    List<AwardRecord> selectByUser(@Param("businessCode") String businessCode, @Param("userId") String userId);

    /**
     * 统计某奖池规则的发放次数
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param ruleCode     奖池规则编码
     * @return 发放次数
     */
    long countByRule(@Param("businessCode") String businessCode,
                     @Param("poolCode") String poolCode,
                     @Param("ruleCode") String ruleCode);

    /**
     * 按发奖限制维度统计成功发放数量
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param ruleCode     奖池规则编码
     * @param goodsCode    奖品编码（GOODS 维度使用）
     * @param userId       用户 ID（USER 维度使用）
     * @param scope        限制维度：USER / RULE / GOODS
     * @param startTime    周期开始时间（含），null 表示不限
     * @param endTime      周期结束时间（不含），null 表示不限
     * @return 成功发放数量
     */
    long countForLimit(@Param("businessCode") String businessCode,
                       @Param("poolCode") String poolCode,
                       @Param("ruleCode") String ruleCode,
                       @Param("goodsCode") String goodsCode,
                       @Param("userId") String userId,
                       @Param("scope") String scope,
                       @Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime);

    /**
     * 统计某奖池内已成功抽奖的次数，用于保底抽奖次数判定
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param userId       用户 ID，仅 USER 范围使用
     * @param scope        统计范围：ALL-全部参与用户累计，USER-每个用户累计
     * @return 成功抽奖次数
     */
    long countDraws(@Param("businessCode") String businessCode,
                    @Param("poolCode") String poolCode,
                    @Param("userId") String userId,
                    @Param("scope") String scope);

    /**
     * 管理端分页查询发奖记录，支持按奖池关键字、来源编码、用户、状态与时间筛选
     *
     * @param page  分页对象
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<AwardRecord> selectPage(@Param("page") IPage<AwardRecord> page,
                                  @Param("query") AwardRecordQueryBO query);

    /**
     * 按业务、来源、奖池、规则、记录编码精确更新发奖状态
     *
     * @return 受影响行数
     */
    int updateSendStatus(@Param("businessCode") String businessCode,
                         @Param("sourceCode") String sourceCode,
                         @Param("poolCode") String poolCode,
                         @Param("ruleCode") String ruleCode,
                         @Param("recordId") Long recordId,
                         @Param("sendStatus") Integer sendStatus,
                         @Param("sendTime") LocalDateTime sendTime,
                         @Param("now") LocalDateTime now);
}
