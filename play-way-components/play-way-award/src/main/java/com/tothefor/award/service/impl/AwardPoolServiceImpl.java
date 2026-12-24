package com.tothefor.award.service.impl;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardPoolStatusBO;
import com.tothefor.award.constant.AwardConstants;
import com.tothefor.award.entity.AwardPool;
import com.tothefor.award.entity.AwardRule;
import com.tothefor.award.mapper.AwardPoolMapper;
import com.tothefor.award.mapper.AwardRuleMapper;
import com.tothefor.award.service.AwardPoolService;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 奖池服务实现，BO 入参、VO 出参，Entity 仅在本类与 Mapper 间流转；
 * 所有读写均带 business_code + pool_code，创建奖池时自动加入系统默认的谢谢参与规则
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class AwardPoolServiceImpl implements AwardPoolService {

    /** 无限库存哨兵值 */
    private static final int STOCK_UNLIMITED = -1;

    /** 奖池 Mapper */
    private final AwardPoolMapper awardPoolMapper;
    /** 奖池规则 Mapper */
    private final AwardRuleMapper awardRuleMapper;

    /**
     * 创建奖池：奖池编码统一由后端生成，写入系统默认的谢谢参与规则
     *
     * @param bo 奖池信息，businessCode 必填，poolCode 入参忽略
     * @return 创建后的奖池，默认启用
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AwardPoolVO createPool(AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        validateTimeRange(bo.getStartTime(), bo.getEndTime());

        String poolCode = BizCodeUtils.poolCode();
        if (Objects.nonNull(awardPoolMapper.selectByCode(bo.getBusinessCode(), poolCode))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "奖池编码已存在");
        }

        LocalDateTime now = LocalDateTime.now();
        AwardPool entity = MapstructUtils.convert(bo, AwardPool.class);
        entity.setPoolCode(poolCode);
        entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        if (awardPoolMapper.insert(entity) <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        insertThanksRule(entity.getBusinessCode(), poolCode, now);
        return MapstructUtils.convert(entity, AwardPoolVO.class);
    }

    /**
     * 更新奖池，业务编码、奖池编码与创建时间沿用原值；起止时间显式写入，支持单端或双端清空
     *
     * @param bo 奖池更新信息，id 必填
     * @return 更新后的奖池
     */
    @Override
    public AwardPoolVO updatePool(AwardPoolBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        if (Objects.nonNull(bo.getStatus())) {
            Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                    BizErrors.E23050015.errorCode(), "奖池状态只能为 0 或 1");
        }
        validateTimeRange(bo.getStartTime(), bo.getEndTime());
        AwardPool exist = getEntityById(bo.getId());
        awardPoolMapper.updatePool(exist.getBusinessCode(), exist.getPoolCode(), exist.getId(),
                bo.getPoolName(), bo.getStartTime(), bo.getEndTime(),
                Objects.nonNull(bo.getStatus()) ? bo.getStatus() : exist.getStatus(),
                LocalDateTime.now());
        return MapstructUtils.convert(getEntityById(bo.getId()), AwardPoolVO.class);
    }

    /**
     * 按 id 查询奖池
     *
     * @param poolId 奖池 id，不能为空
     * @return 奖池，不存在时抛异常
     */
    @Override
    public AwardPoolVO getById(Long poolId) {
        return MapstructUtils.convert(getEntityById(poolId), AwardPoolVO.class);
    }

    /**
     * 按业务编码与奖池编码查询奖池
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 奖池，不存在时抛异常
     */
    @Override
    public AwardPoolVO getByCode(String businessCode, String poolCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(poolCode, BizErrors.E23000003);
        AwardPool pool = awardPoolMapper.selectByCode(businessCode, poolCode);
        if (!Objects.nonNull(pool)) {
            throw new BizRuntimeException(BizErrors.E23050014.errorCode(), "奖池不存在: " + poolCode);
        }
        return MapstructUtils.convert(pool, AwardPoolVO.class);
    }

    /**
     * 查询业务下的全部启用奖池
     *
     * @param businessCode 业务编码
     * @return 奖池列表，无数据时返回空列表
     */
    @Override
    public List<AwardPoolVO> listByBusinessCode(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        return MapstructUtils.convert(awardPoolMapper.selectByBusinessCode(businessCode), AwardPoolVO.class);
    }

    @Override
    public List<AwardPoolVO> listAllByBusinessCode(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        return MapstructUtils.convert(awardPoolMapper.selectAllByBusinessCode(businessCode), AwardPoolVO.class);
    }

    /**
     * 按业务编码、关键字与状态筛选奖池，供后台管理使用
     */
    @Override
    public List<AwardPoolVO> listPoolsByCondition(String businessCode, String keyword, Integer status) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        String safeKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return MapstructUtils.convert(awardPoolMapper.selectPoolsByCondition(businessCode, safeKeyword, status),
                AwardPoolVO.class);
    }

    /**
     * 启用或禁用奖池，仅更新状态与更新时间，避免覆盖并发修改的其他字段
     *
     * @param bo 状态变更信息，poolId 与目标状态必填
     * @return 状态变更后的奖池
     */
    @Override
    public AwardPoolVO changeStatus(AwardPoolStatusBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getPoolId(), BizErrors.E23000005);
        Condition.checkNotNull(bo.getStatus(), BizErrors.E23000003.errorCode(), "奖池状态不能为空");
        Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                BizErrors.E23050015.errorCode(), "奖池状态只能为 0 或 1");
        AwardPool exist = getEntityById(bo.getPoolId());
        awardPoolMapper.updateStatus(exist.getBusinessCode(), exist.getPoolCode(), exist.getId(),
                bo.getStatus(), LocalDateTime.now());
        return MapstructUtils.convert(getEntityById(bo.getPoolId()), AwardPoolVO.class);
    }

    /**
     * 写入系统内置「谢谢参与」兜底规则：使用保留编码，不依赖 pw_goods 中的任何道具配置，
     * 始终启用、不限库存，概率按 100 - 用户规则概率之和动态计算。
     *
     * @param businessCode 业务编码
     * @param poolCode     奖池编码
     * @param now          当前时间
     */
    private void insertThanksRule(String businessCode, String poolCode, LocalDateTime now) {
        AwardRule rule = new AwardRule();
        rule.setBusinessCode(businessCode);
        rule.setPoolCode(poolCode);
        rule.setRuleCode(BizCodeUtils.ruleCode());
        rule.setGoodsCode(AwardConstants.SYSTEM_THANKS_GOODS_CODE);
        rule.setProbability(BigDecimal.ZERO.setScale(2));
        rule.setStock(STOCK_UNLIMITED);
        rule.setRemainStock(STOCK_UNLIMITED);
        rule.setStatus(1);
        rule.setCreateTime(now);
        rule.setUpdateTime(now);
        awardRuleMapper.insert(rule);
    }

    /**
     * 删除奖池，并级联清理该奖池下的全部规则；历史发奖记录保留以便追溯
     *
     * @param poolId 奖池 id，不能为空
     * @return 删除成功返回 true
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePool(Long poolId) {
        AwardPool exist = getEntityById(poolId);
        awardRuleMapper.deleteByPoolCode(exist.getBusinessCode(), exist.getPoolCode());
        return awardPoolMapper.deletePool(exist.getBusinessCode(), exist.getPoolCode(), exist.getId()) > 0;
    }

    /**
     * 校验奖池有效期：两端都有值时开始时间必须早于结束时间
     */
    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (Objects.nonNull(startTime) && Objects.nonNull(endTime) && !startTime.isBefore(endTime)) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "结束时间必须晚于开始时间");
        }
    }

    /**
     * 按 id 取奖池实体，缺失时抛异常
     *
     * @param poolId 奖池 id
     * @return 奖池实体
     */
    private AwardPool getEntityById(Long poolId) {
        Condition.checkNotNull(poolId, BizErrors.E23000005);
        AwardPool pool = awardPoolMapper.selectById(poolId);
        if (!Objects.nonNull(pool)) {
            throw new BizRuntimeException(BizErrors.E23050014.errorCode(), "奖池不存在: " + poolId);
        }
        return pool;
    }
}
