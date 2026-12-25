package com.tothefor.award.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.entity.AwardRecord;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 发奖记录 Mapper */
public interface AwardRecordMapper extends BaseMapper<AwardRecord> {

    /**
     * 查询用户的发奖记录
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID
     */
    List<AwardRecord> selectByUser(@Param("businessCode") String businessCode, @Param("userId") String userId);

    /**
     * 按发奖限制维度统计成功发放数量
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param ruleCode     奖池规则编码
     * @param goodsCode    奖品编码
     * @param userId       用户 ID
     * @param scope        限制维度：USER / RULE / GOODS
     * @param startTime    周期开始时间，null 表示不限
     * @param endTime      周期结束时间，null 表示不限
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
     * 统计某奖池内已成功抽奖的次数
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param userId       用户 ID
     * @param scope        统计范围：ALL-全部参与用户累计，USER-每个用户累计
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
     */
    IPage<AwardRecord> selectPage(@Param("page") IPage<AwardRecord> page,
                                  @Param("query") AwardRecordQueryBO query);

    /** 按记录主键与原状态 CAS 更新发奖状态 */
    int updateSendStatus(@Param("recordId") Long recordId,
                         @Param("expectedStatus") Integer expectedStatus,
                         @Param("sendStatus") Integer sendStatus,
                         @Param("sendTime") LocalDateTime sendTime,
                         @Param("now") LocalDateTime now);
}
