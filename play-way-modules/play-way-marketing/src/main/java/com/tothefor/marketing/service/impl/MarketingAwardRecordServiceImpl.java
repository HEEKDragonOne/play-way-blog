package com.tothefor.marketing.service.impl;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.BizErrors;
import com.tothefor.core.entity.PageResult;
import com.tothefor.core.util.Condition;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.MarketingAwardRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * 后台发奖记录管理服务实现，统一绑定默认业务编码并做归属隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class MarketingAwardRecordServiceImpl implements MarketingAwardRecordService {

    /** 后台手动回滚默认原因 */
    private static final String DEFAULT_ROLLBACK_REASON = "后台手动回滚";

    private final AwardApi awardApi;

    @Override
    public PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query) {
        Condition.checkNotNull(query, BizErrors.E23000004);
        query.setBusinessCode(MarketingConstants.DEFAULT_BUSINESS_CODE);
        return awardApi.pageRecords(query);
    }

    @Override
    public AwardRecordVO getRecord(Long recordId) {
        return requireOwned(recordId);
    }

    @Override
    public AwardRecordVO resend(Long recordId) {
        requireOwned(recordId);
        awardApi.resendPrize(MarketingConstants.DEFAULT_BUSINESS_CODE, recordId);
        return awardApi.getRecordById(recordId);
    }

    @Override
    public AwardRecordVO rollback(Long recordId, String reason) {
        requireOwned(recordId);
        String safeReason = StringUtils.hasText(reason) ? reason.trim() : DEFAULT_ROLLBACK_REASON;
        awardApi.rollbackSendPrize(recordId, safeReason);
        return awardApi.getRecordById(recordId);
    }

    /**
     * 校验发奖记录属于当前项目，避免跨业务操作
     */
    private AwardRecordVO requireOwned(Long recordId) {
        Condition.checkNotNull(recordId, BizErrors.E23050008);
        AwardRecordVO vo = awardApi.getRecordById(recordId);
        Condition.checkTrue(Objects.nonNull(vo)
                        && MarketingConstants.DEFAULT_BUSINESS_CODE.equals(vo.getBusinessCode()),
                BizErrors.E23000007);
        return vo;
    }
}
