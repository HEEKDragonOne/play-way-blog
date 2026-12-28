package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.enums.AwardSendStatusEnum;
import com.tothefor.award.enums.LimitPeriodEnum;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.service.LockService;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.LockKeyUtils;
import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.vo.GradeResultVO;
import com.tothefor.marketing.service.MarketingDailyLoginService;
import com.tothefor.marketing.vo.DailyLoginPrizeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** 前台每日登录奖励实现：按通用奖池发奖，业务侧限制每天仅中奖一次 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketingDailyLoginServiceImpl implements MarketingDailyLoginService {

    private static final Duration LOCK_LEASE = Duration.ofSeconds(30);

    private final AwardApi awardApi;
    private final GradeApi gradeApi;
    private final LockService lockService;

    @Override
    public DailyLoginPrizeVO claim(String userId) {
        Condition.checkNotBlank(userId, BizErrors.E23000009);
        String lockKey = LockKeyUtils.build("daily-login-reward", CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.DAILY_LOGIN_POOL_CODE, userId);
        lockService.lock(lockKey, LOCK_LEASE);
        try {
            if (hasWonToday(userId)) {
                return null;
            }
            AwardRecordVO record = awardApi.sendByPool(CoreConstants.DEFAULT_BUSINESS_CODE,
                    CoreConstants.DAILY_LOGIN_POOL_CODE, userId, CoreConstants.DAILY_LOGIN_SOURCE_CODE);
            if (record == null) {
                return null;
            }
            DailyLoginPrizeVO vo = toVO(record);
            GradeResultVO gradeResult = syncExperience(userId, record);
            if (Objects.nonNull(gradeResult) && gradeResult.isUpgraded()) {
                vo.setUpgradeMessage(buildUpgradeMessage(gradeResult));
            }
            return vo;
        } catch (Exception e) {
            log.warn("每日登录奖励发放失败，不影响访问: userId={}", userId, e);
            return null;
        } finally {
            lockService.unlock(lockKey);
        }
    }

    /** 当天是否已在每日登录奖池中奖（谢谢参与与发放失败不算） */
    private boolean hasWonToday(String userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dayStart = LimitPeriodEnum.DAY.startTime(now);
        LocalDateTime dayEnd = LimitPeriodEnum.DAY.endTime(now);
        List<AwardRecordVO> records = awardApi.getUserPrizeRecords(CoreConstants.DEFAULT_BUSINESS_CODE, userId);
        if (Objects.isNull(records)) {
            return false;
        }
        return records.stream().anyMatch(r -> Objects.nonNull(r)
                && CoreConstants.DAILY_LOGIN_POOL_CODE.equals(r.getPoolCode())
                && CoreConstants.DAILY_LOGIN_SOURCE_CODE.equals(r.getSourceCode())
                && AwardSendStatusEnum.isEffectiveWin(r.getSendStatus())
                && GoodsTypeEnum.THANKS != r.getPrizeType()
                && inDay(r, dayStart, dayEnd));
    }

    private boolean inDay(AwardRecordVO record, LocalDateTime start, LocalDateTime end) {
        LocalDateTime time = Objects.nonNull(record.getSendTime()) ? record.getSendTime() : record.getCreateTime();
        return Objects.nonNull(time) && !time.isBefore(start) && time.isBefore(end);
    }

    /** 抽中等级经验值道具时同步累加用户等级经验，同步失败不影响发奖 */
    private GradeResultVO syncExperience(String userId, AwardRecordVO record) {
        if (GoodsTypeEnum.THANKS == record.getPrizeType()
                || !CoreConstants.GRADE_EXPERIENCE_GOODS_CODE.equals(record.getGoodsCode())
                || record.getPrizeValue() == null || record.getPrizeValue() <= 0) {
            return null;
        }
        try {
            return gradeApi.submitScore(CoreConstants.DEFAULT_BUSINESS_CODE,
                    CoreConstants.USER_GRADE_CODE, userId, record.getPrizeValue(), false);
        } catch (Exception e) {
            log.warn("每日登录经验同步失败，不影响发奖: userId={}, prizeValue={}",
                    userId, record.getPrizeValue(), e);
            return null;
        }
    }

    /** 组装等级升级与升级奖励提示文案 */
    private String buildUpgradeMessage(GradeResultVO gradeResult) {
        String levelName = Objects.nonNull(gradeResult.getCurrentGradeName())
                ? gradeResult.getCurrentGradeName()
                : String.valueOf(gradeResult.getCurrentGradeId());
        StringBuilder message = new StringBuilder("等级升级至「").append(levelName).append("」");
        AwardRecordVO award = gradeResult.getUpgradeAward();
        if (Objects.nonNull(award)) {
            if (GoodsTypeEnum.THANKS == award.getPrizeType()) {
                message.append("，升级奖励：谢谢参与");
            } else {
                long quantity = Objects.nonNull(award.getPrizeValue()) ? award.getPrizeValue() : 1L;
                message.append("，获得升级奖励：").append(award.getPrizeName()).append(" × ").append(quantity);
            }
        }
        return message.toString();
    }

    private DailyLoginPrizeVO toVO(AwardRecordVO record) {
        DailyLoginPrizeVO vo = new DailyLoginPrizeVO();
        boolean won = GoodsTypeEnum.THANKS != record.getPrizeType();
        boolean needReceive = Objects.equals(record.getSendStatus(), AwardSendStatusEnum.PENDING.getValue());
        long quantity = record.getPrizeValue() == null ? 1L : record.getPrizeValue();
        vo.setWon(won);
        vo.setPrizeName(record.getPrizeName());
        vo.setPrizeValue(record.getPrizeValue());
        vo.setNeedReceive(needReceive);
        if (won) {
            vo.setMessage("每日登录奖励：获得 " + record.getPrizeName() + " × " + quantity
                    + (needReceive ? "，请前往领取" : ""));
        } else {
            vo.setMessage("每日登录奖励：谢谢参与");
        }
        return vo;
    }
}
