package com.tothefor.goods.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.entity.Goods;
import com.tothefor.goods.entity.GoodsRecord;
import com.tothefor.goods.enums.GoodsChangeTypeEnum;
import com.tothefor.goods.mapper.GoodsMapper;
import com.tothefor.goods.mapper.GoodsRecordMapper;
import com.tothefor.goods.service.GoodsRecordService;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 道具获取/消耗记录服务实现，所有统计均基于单张 pw_goods_record 表，以奖品编码关联道具。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class GoodsRecordServiceImpl implements GoodsRecordService {

    /** 查询记录时的默认最大条数 */
    private static final int DEFAULT_LIMIT = 100;

    /** 查询记录时的最大允许条数，防止大表全量拉取 */
    private static final int MAX_LIMIT = 500;

    /** 来源/去向字符串最大长度，与数据库字段保持一致 */
    private static final int MAX_SOURCE_LENGTH = 128;

    private final GoodsMapper goodsMapper;

    private final GoodsRecordMapper goodsRecordMapper;

    @Override
    public GoodsRecordVO createRecord(GoodsRecordBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getGoodsCode(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getUserId(), BizErrors.E23000003.errorCode(), "用户ID不能为空");
        Condition.checkNotNull(bo.getChangeType(), BizErrors.E23000003.errorCode(), "变动类型不能为空");
        Condition.checkNotNull(bo.getQuantity(), BizErrors.E23000003.errorCode(), "变动数量不能为空");
        Condition.checkTrue(bo.getQuantity() > 0, BizErrors.E23000003.errorCode(), "变动数量必须为正整数");
        Condition.checkNotBlank(bo.getSource(), BizErrors.E23000003.errorCode(), "来源/去向不能为空");
        Condition.checkTrue(bo.getSource().length() <= MAX_SOURCE_LENGTH,
                BizErrors.E23000003.errorCode(), "来源/去向不能超过128个字符");

        Condition.checkNotNull(goodsMapper.selectByBusinessCodeAndCode(bo.getBusinessCode(), bo.getGoodsCode()),
                BizErrors.E23110001);

        GoodsRecord entity = MapstructUtils.convert(bo, GoodsRecord.class);
        entity.setId(null);
        entity.setCreateTime(LocalDateTime.now());
        if (goodsRecordMapper.insert(entity) <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return MapstructUtils.convert(entity, GoodsRecordVO.class);
    }

    @Override
    public List<GoodsRecordVO> listRecords(String businessCode, String goodsCode, String userId,
                                           String changeType, Integer limit) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        GoodsChangeTypeEnum type = null;
        if (Objects.nonNull(changeType) && !changeType.isBlank()) {
            type = GoodsChangeTypeEnum.ofName(changeType.trim());
            Condition.checkNotNull(type, BizErrors.E23000003.errorCode(), "变动类型值不合法，仅支持 ACQUIRE/CONSUME");
        }
        GoodsChangeTypeEnum finalType = type;
        List<GoodsRecord> list = goodsRecordMapper.selectList(
                Wrappers.lambdaQuery(GoodsRecord.class)
                        .eq(GoodsRecord::getBusinessCode, businessCode)
                        .eq(Objects.nonNull(goodsCode) && !goodsCode.isBlank(), GoodsRecord::getGoodsCode, goodsCode)
                        .eq(Objects.nonNull(userId) && !userId.isBlank(), GoodsRecord::getUserId, userId)
                        .eq(Objects.nonNull(finalType), GoodsRecord::getChangeType, finalType)
                        .orderByDesc(GoodsRecord::getCreateTime)
                        .orderByDesc(GoodsRecord::getId)
                        .last("LIMIT " + normalizeLimit(limit)));
        return MapstructUtils.convert(list, GoodsRecordVO.class);
    }

    @Override
    public List<GoodsIssueStatsVO> getIssueStats(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        List<Goods> goodsList = goodsMapper.selectAllByBusinessCode(businessCode);
        Map<String, GoodsIssueStatsVO> statsByGoodsCode = new LinkedHashMap<>();
        for (Goods goods : goodsList) {
            GoodsIssueStatsVO stat = new GoodsIssueStatsVO();
            stat.setGoodsCode(goods.getGoodsCode());
            stat.setGoodsName(goods.getGoodsName());
            statsByGoodsCode.put(goods.getGoodsCode(), stat);
        }
        for (GoodsIssueStatsVO item : goodsRecordMapper.selectStats(businessCode)) {
            GoodsIssueStatsVO stat = statsByGoodsCode.computeIfAbsent(item.getGoodsCode(), code -> {
                GoodsIssueStatsVO created = new GoodsIssueStatsVO();
                created.setGoodsCode(code);
                created.setGoodsName(item.getGoodsName());
                return created;
            });
            if (Objects.isNull(stat.getGoodsName())) {
                stat.setGoodsName(item.getGoodsName());
            }
            stat.setAcquireCount(safe(item.getAcquireCount()));
            stat.setAcquireQuantity(safe(item.getAcquireQuantity()));
            stat.setConsumeQuantity(safe(item.getConsumeQuantity()));
            stat.setNetQuantity(safe(item.getNetQuantity()));
        }
        return new ArrayList<>(statsByGoodsCode.values());
    }

    private int normalizeLimit(Integer limit) {
        if (Objects.isNull(limit) || limit <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
    }

    private long safe(Long value) {
        return Objects.nonNull(value) ? value : 0L;
    }
}
