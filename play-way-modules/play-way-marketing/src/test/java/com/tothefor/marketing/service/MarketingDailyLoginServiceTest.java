package com.tothefor.marketing.service;

import com.tothefor.award.api.AwardApi;
import com.tothefor.award.enums.AwardSendStatusEnum;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.constant.CoreConstants;
import com.tothefor.core.service.LockService;
import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.grade.api.GradeApi;
import com.tothefor.grade.vo.GradeResultVO;
import com.tothefor.marketing.service.impl.MarketingDailyLoginServiceImpl;
import com.tothefor.marketing.vo.DailyLoginPrizeVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarketingDailyLoginServiceTest {

    @Mock
    private AwardApi awardApi;

    @Mock
    private GradeApi gradeApi;

    @Mock
    private LockService lockService;

    private MarketingDailyLoginServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MarketingDailyLoginServiceImpl(awardApi, gradeApi, lockService);
        lenient().when(lockService.lock(anyString(), any(Duration.class))).thenReturn(true);
    }

    @Test
    @DisplayName("首次领取按通用奖池发奖并同步等级经验")
    void claimFirstTimeDrawsAndSyncsExperience() {
        when(awardApi.getUserPrizeRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "1"))
                .thenReturn(Collections.emptyList());
        AwardRecordVO record = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        record.setGoodsCode(CoreConstants.GRADE_EXPERIENCE_GOODS_CODE);
        when(awardApi.sendByPool(CoreConstants.DEFAULT_BUSINESS_CODE, CoreConstants.DAILY_LOGIN_POOL_CODE,
                "1", CoreConstants.DAILY_LOGIN_SOURCE_CODE)).thenReturn(record);

        DailyLoginPrizeVO vo = service.claim("1");

        assertNotNull(vo);
        assertTrue(vo.isWon());
        assertFalse(vo.isNeedReceive());
        assertEquals("等级经验值", vo.getPrizeName());
        assertEquals(10L, vo.getPrizeValue());
        assertEquals("每日登录奖励：获得 等级经验值 × 10", vo.getMessage());
        verify(gradeApi).submitScore(CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.USER_GRADE_CODE, "1", 10L, false);
        verify(lockService).unlock(anyString());
    }

    @Test
    @DisplayName("经验触发升级时回传升级及升级奖励提示文案")
    void claimIncludesUpgradeAwardMessage() {
        when(awardApi.getUserPrizeRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "1"))
                .thenReturn(Collections.emptyList());
        AwardRecordVO record = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        when(awardApi.sendByPool(CoreConstants.DEFAULT_BUSINESS_CODE, CoreConstants.DAILY_LOGIN_POOL_CODE,
                "1", CoreConstants.DAILY_LOGIN_SOURCE_CODE)).thenReturn(record);

        GradeResultVO gradeResult = new GradeResultVO();
        gradeResult.setUpgraded(true);
        gradeResult.setCurrentGradeId(2);
        gradeResult.setCurrentGradeName("研墨试笔");
        AwardRecordVO upgradeAward = new AwardRecordVO();
        upgradeAward.setPrizeName("积分");
        upgradeAward.setPrizeType(GoodsTypeEnum.POINTS);
        upgradeAward.setPrizeValue(10L);
        gradeResult.setUpgradeAward(upgradeAward);
        when(gradeApi.submitScore(CoreConstants.DEFAULT_BUSINESS_CODE,
                CoreConstants.USER_GRADE_CODE, "1", 10L, false)).thenReturn(gradeResult);

        DailyLoginPrizeVO vo = service.claim("1");

        assertNotNull(vo);
        assertEquals("等级升级至「研墨试笔」，获得升级奖励：积分 × 10", vo.getUpgradeMessage());
    }

    @Test
    @DisplayName("当天已中奖时直接返回 null，不重复抽奖")
    void claimSkipsWhenAlreadyWonToday() {
        when(awardApi.getUserPrizeRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "1"))
                .thenReturn(List.of(prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue())));

        assertNull(service.claim("1"));
        verify(awardApi, never()).sendByPool(anyString(), anyString(), anyString(), anyString());
        verify(gradeApi, never()).submitScore(anyString(), anyString(), anyString(), anyLong(), anyBoolean());
        verify(lockService).unlock(anyString());
    }

    @Test
    @DisplayName("昨天中奖、失败记录与谢谢参与均不阻挡当天领取")
    void claimIgnoresYesterdayFailedAndThanksRecords() {
        AwardRecordVO yesterday = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        yesterday.setCreateTime(LocalDateTime.now().minusDays(1));
        AwardRecordVO failed = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.FAILED.getValue());
        AwardRecordVO thanks = prizeRecord(GoodsTypeEnum.THANKS, 1L, AwardSendStatusEnum.SENT.getValue());
        when(awardApi.getUserPrizeRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "1"))
                .thenReturn(List.of(yesterday, failed, thanks));
        AwardRecordVO record = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        when(awardApi.sendByPool(anyString(), anyString(), eq("1"), anyString())).thenReturn(record);

        assertNotNull(service.claim("1"));
    }

    @Test
    @DisplayName("其它奖池或来源的中奖记录不影响每日登录奖励")
    void claimIgnoresOtherPoolOrSource() {
        AwardRecordVO otherPool = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        otherPool.setPoolCode("OTHER_POOL");
        AwardRecordVO otherSource = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        otherSource.setSourceCode("OTHER_SOURCE");
        when(awardApi.getUserPrizeRecords(CoreConstants.DEFAULT_BUSINESS_CODE, "1"))
                .thenReturn(List.of(otherPool, otherSource));
        AwardRecordVO record = prizeRecord(GoodsTypeEnum.VIRTUAL, 10L, AwardSendStatusEnum.SENT.getValue());
        when(awardApi.sendByPool(anyString(), anyString(), eq("1"), anyString())).thenReturn(record);

        assertNotNull(service.claim("1"));
    }

    @Test
    @DisplayName("发奖异常时降级为 null，不影响访问")
    void claimFallsBackWhenAwardFails() {
        when(awardApi.getUserPrizeRecords(anyString(), anyString())).thenReturn(Collections.emptyList());
        when(awardApi.sendByPool(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("pool disabled"));

        assertNull(service.claim("1"));
        verify(lockService).unlock(anyString());
    }

    private AwardRecordVO prizeRecord(GoodsTypeEnum type, Long value, Integer sendStatus) {
        AwardRecordVO record = new AwardRecordVO();
        record.setBusinessCode(CoreConstants.DEFAULT_BUSINESS_CODE);
        record.setPoolCode(CoreConstants.DAILY_LOGIN_POOL_CODE);
        record.setSourceCode(CoreConstants.DAILY_LOGIN_SOURCE_CODE);
        record.setGoodsCode(CoreConstants.GRADE_EXPERIENCE_GOODS_CODE);
        record.setUserId("1");
        record.setPrizeName("等级经验值");
        record.setPrizeType(type);
        record.setPrizeValue(value);
        record.setSendStatus(sendStatus);
        record.setCreateTime(LocalDateTime.now());
        return record;
    }
}
