package com.tothefor.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.entity.Goods;
import com.tothefor.goods.mapper.GoodsMapper;
import com.tothefor.goods.service.GoodsService;
import com.tothefor.goods.vo.GoodsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** 奖品定义服务实现 */
@Service
@RequiredArgsConstructor
public class GoodsServiceImpl implements GoodsService {

    /** 每次中奖默认发放数量 */
    private static final long DEFAULT_GOODS_VALUE = 1L;

    private final GoodsMapper goodsMapper;

    @Override
    public GoodsVO createGoods(GoodsBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getGoodsName(), BizErrors.E23000003.errorCode(), "奖品名称不能为空");
        validateGoodsFields(bo);

        String goodsCode = BizCodeUtils.goodsCode();
        if (Objects.nonNull(goodsMapper.selectByCode(bo.getBusinessCode(), goodsCode))) {
            throw new BizRuntimeException(BizErrors.E23000003.errorCode(), "奖品编码已存在");
        }

        Goods entity = MapstructUtils.convert(bo, Goods.class);
        entity.setGoodsCode(goodsCode);
        entity.setGoodsValue(Objects.nonNull(bo.getGoodsValue()) ? bo.getGoodsValue() : DEFAULT_GOODS_VALUE);
        entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
        LocalDateTime now = LocalDateTime.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        if (goodsMapper.insert(entity) <= 0) {
            throw new BizRuntimeException(BizErrors.E23000010);
        }
        return MapstructUtils.convert(entity, GoodsVO.class);
    }

    @Override
    public GoodsVO getById(Long goodsId) {
        Condition.checkNotNull(goodsId, BizErrors.E23000005);
        Goods goods = goodsMapper.selectById(goodsId);
        if (!Objects.nonNull(goods)) {
            throw new BizRuntimeException(BizErrors.E23110001);
        }
        return MapstructUtils.convert(goods, GoodsVO.class);
    }

    @Override
    public int updateGoods(GoodsBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotBlank(bo.getGoodsName(), BizErrors.E23000003.errorCode(), "奖品名称不能为空");
        validateGoodsFields(bo);

        LambdaUpdateWrapper<Goods> update = Wrappers.lambdaUpdate(Goods.class)
                .set(Goods::getGoodsName, bo.getGoodsName())
                .set(Goods::getGoodsType, bo.getGoodsType())
                .set(Goods::getGoodsValue, Objects.nonNull(bo.getGoodsValue()) ? bo.getGoodsValue() : DEFAULT_GOODS_VALUE)
                .set(Goods::getIcon, bo.getIcon())
                .set(Goods::getIconUnclaimed, bo.getIconUnclaimed())
                .set(Goods::getIconClaimed, bo.getIconClaimed())
                .set(Goods::getIconPending, bo.getIconPending())
                .set(Goods::getDescription, bo.getDescription());
        if (Objects.nonNull(bo.getStatus())) {
            update.set(Goods::getStatus, bo.getStatus());
        }
        update.set(Goods::getUpdateTime, LocalDateTime.now())
                .eq(Goods::getId, bo.getId())
                .eq(Goods::getBusinessCode, bo.getBusinessCode());
        return goodsMapper.update(null, update);
    }

    @Override
    public GoodsVO getByCode(String businessCode, String goodsCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(goodsCode, BizErrors.E23000003.errorCode(), "奖品编码不能为空");
        Goods goods = goodsMapper.selectByCode(businessCode, goodsCode);
        return MapstructUtils.convert(goods, GoodsVO.class);
    }

    @Override
    public List<GoodsVO> listAllByBusinessCode(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        return MapstructUtils.convert(goodsMapper.selectAllByBusinessCode(businessCode), GoodsVO.class);
    }

    @Override
    public List<GoodsVO> listGoodsByCondition(String businessCode, String keyword, Integer status) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        String safeKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return MapstructUtils.convert(goodsMapper.selectGoodsByCondition(businessCode, safeKeyword, status), GoodsVO.class);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        Condition.checkNotNull(id, BizErrors.E23000005);
        Condition.checkTrue(Objects.nonNull(status) && (status == 0 || status == 1),
                BizErrors.E23000003.errorCode(), "奖品状态值不合法，仅支持 0-禁用、1-启用");
        return goodsMapper.update(null, Wrappers.lambdaUpdate(Goods.class)
                .set(Goods::getStatus, status)
                .set(Goods::getUpdateTime, LocalDateTime.now())
                .eq(Goods::getId, id));
    }

    @Override
    public void deleteById(Long goodsId) {
        Condition.checkNotNull(goodsId, BizErrors.E23000005);
        if (goodsMapper.deleteById(goodsId) <= 0) {
            throw new BizRuntimeException(BizErrors.E23110001);
        }
    }

    /**
     * 校验奖品类型、发放数量与状态字段的合法性
     *
     * @param bo 奖品入参
     */
    private void validateGoodsFields(GoodsBO bo) {
        Condition.checkNotNull(bo.getGoodsType(), BizErrors.E23000003.errorCode(), "奖品类型不能为空");
        if (Objects.nonNull(bo.getGoodsValue())) {
            Condition.checkTrue(bo.getGoodsValue() > 0, BizErrors.E23000003.errorCode(), "发放数量必须大于 0");
        }
        if (Objects.nonNull(bo.getStatus())) {
            Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                    BizErrors.E23000003.errorCode(), "奖品状态值不合法，仅支持 0-禁用、1-启用");
        }
    }
}
