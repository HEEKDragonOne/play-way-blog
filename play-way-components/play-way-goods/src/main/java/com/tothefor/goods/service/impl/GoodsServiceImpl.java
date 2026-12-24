package com.tothefor.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.core.BizErrors;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.core.util.BizCodeUtils;
import com.tothefor.core.util.Condition;
import com.tothefor.core.util.MapstructUtils;
import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.bo.GoodsStatusBO;
import com.tothefor.goods.entity.Goods;
import com.tothefor.goods.mapper.GoodsMapper;
import com.tothefor.goods.service.GoodsService;
import com.tothefor.goods.vo.GoodsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 奖品定义服务实现，负责奖品定义的创建、更新、查询与启用/禁用。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class GoodsServiceImpl implements GoodsService {

    /** 奖品编码冲突时的最大重试次数 */
    private static final int MAX_CODE_RETRY = 5;

    /** 每次中奖默认发放数量 */
    private static final long DEFAULT_GOODS_VALUE = 1L;

    /**
     * 奖品定义数据访问接口
     */
    private final GoodsMapper goodsMapper;

    /**
     * 创建奖品定义：校验业务编码、名称与类型，由后端生成 goodsCode，默认启用。
     *
     * @param bo 奖品定义信息，businessCode 必填，goodsCode 由后端生成
     * @return 创建后的奖品定义，含自增 id
     */
    @Override
    public GoodsVO createGoods(GoodsBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotBlank(bo.getGoodsName(), BizErrors.E23000003.errorCode(), "奖品名称不能为空");
        validateGoodsFields(bo, true);

        for (int attempt = 0; attempt < MAX_CODE_RETRY; attempt++) {
            Goods entity = MapstructUtils.convert(bo, Goods.class);
            // 入参中的 goodsCode 永远不生效，由后端生成并依赖唯一键保证并发安全
            entity.setId(null);
            entity.setGoodsCode(BizCodeUtils.goodsCode());
            entity.setGoodsValue(Objects.nonNull(bo.getGoodsValue()) ? bo.getGoodsValue() : DEFAULT_GOODS_VALUE);
            entity.setStatus(Objects.nonNull(bo.getStatus()) ? bo.getStatus() : 1);
            LocalDateTime now = LocalDateTime.now();
            entity.setCreateTime(now);
            entity.setUpdateTime(now);
            try {
                if (goodsMapper.insert(entity) <= 0) {
                    throw new BizRuntimeException(BizErrors.E23000010);
                }
                return MapstructUtils.convert(entity, GoodsVO.class);
            } catch (DuplicateKeyException e) {
                if (attempt == MAX_CODE_RETRY - 1) {
                    throw new BizRuntimeException(BizErrors.E23110003);
                }
            }
        }
        throw new BizRuntimeException(BizErrors.E23000010);
    }

    /**
     * 按表主键 pw_goods.id 查询奖品定义。
     *
     * @param goodsId 奖品定义主键（pw_goods.id），不是奖品编码，不能为空
     * @return 奖品定义，不存在时抛异常
     */
    @Override
    public GoodsVO getById(Long goodsId) {
        Condition.checkNotNull(goodsId, BizErrors.E23000005);
        Goods goods = goodsMapper.selectById(goodsId);
        if (!Objects.nonNull(goods)) {
            throw new BizRuntimeException(BizErrors.E23110001);
        }
        return MapstructUtils.convert(goods, GoodsVO.class);
    }

    /**
     * 按主键更新当前业务下的奖品定义，仅更新入参中显式传入的字段，不改 goodsCode 与创建时间。
     *
     * @param bo 奖品更新信息，businessCode 指定所属业务，id 指定要更新的奖品主键
     * @return 更新后的奖品定义
     */
    @Override
    public GoodsVO updateGoods(GoodsBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotBlank(bo.getBusinessCode(), BizErrors.E23000008);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        validateGoodsFields(bo, false);

        LambdaUpdateWrapper<Goods> update = Wrappers.lambdaUpdate(Goods.class);
        if (Objects.nonNull(bo.getGoodsName())) {
            update.set(Goods::getGoodsName, bo.getGoodsName());
        }
        if (Objects.nonNull(bo.getGoodsType())) {
            update.set(Goods::getGoodsType, bo.getGoodsType());
        }
        if (Objects.nonNull(bo.getGoodsValue())) {
            update.set(Goods::getGoodsValue, bo.getGoodsValue());
        }
        if (Objects.nonNull(bo.getIcon())) {
            update.set(Goods::getIcon, bo.getIcon());
        }
        if (Objects.nonNull(bo.getIconUnclaimed())) {
            update.set(Goods::getIconUnclaimed, bo.getIconUnclaimed());
        }
        if (Objects.nonNull(bo.getIconClaimed())) {
            update.set(Goods::getIconClaimed, bo.getIconClaimed());
        }
        if (Objects.nonNull(bo.getIconPending())) {
            update.set(Goods::getIconPending, bo.getIconPending());
        }
        if (Objects.nonNull(bo.getDescription())) {
            update.set(Goods::getDescription, bo.getDescription());
        }
        if (Objects.nonNull(bo.getStatus())) {
            update.set(Goods::getStatus, bo.getStatus());
        }
        update.set(Goods::getUpdateTime, LocalDateTime.now())
                .eq(Goods::getId, bo.getId())
                .eq(Goods::getBusinessCode, bo.getBusinessCode());
        if (goodsMapper.update(null, update) <= 0) {
            throw new BizRuntimeException(BizErrors.E23110001);
        }
        return MapstructUtils.convert(goodsMapper.selectByBusinessCodeAndId(bo.getBusinessCode(), bo.getId()), GoodsVO.class);
    }

    /**
     * 查询指定业务下的启用奖品。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @return 奖品定义列表，无数据时返回空列表
     */
    @Override
    public List<GoodsVO> listByBusinessCode(String businessCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        return MapstructUtils.convert(goodsMapper.selectByBusinessCode(businessCode), GoodsVO.class);
    }

    /**
     * 按业务编码与奖品编码查询奖品定义，编码为 goods_code，不是表主键 id。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @param goodsCode  奖品编码（goods_code），不是奖品主键，不能为空
     * @return 奖品定义，不存在时返回 null
     */
    @Override
    public GoodsVO getByCode(String businessCode, String goodsCode) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotBlank(goodsCode, BizErrors.E23000003.errorCode(), "奖品编码不能为空");
        Goods goods = goodsMapper.selectByCode(businessCode, goodsCode);
        return MapstructUtils.convert(goods, GoodsVO.class);
    }

    /**
     * 查询指定业务下的全部奖品定义（含已禁用），供后台管理使用。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @return 奖品定义列表，无数据时返回空列表
     */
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

    /**
     * 启用或禁用奖品定义，只更新状态与更新时间两列，避免并发覆盖其他字段。
     *
     * @param bo 状态变更信息，含 id 与目标状态（1-启用，0-禁用），可传 businessCode 限定业务归属
     * @return 状态变更后的奖品定义
     */
    @Override
    public GoodsVO changeStatus(GoodsStatusBO bo) {
        Condition.checkNotNull(bo, BizErrors.E23000004);
        Condition.checkNotNull(bo.getId(), BizErrors.E23000005);
        Condition.checkNotNull(bo.getStatus(), BizErrors.E23000003.errorCode(), "奖品状态不能为空");
        Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                BizErrors.E23000003.errorCode(), "奖品状态值不合法，仅支持 0-禁用、1-启用");

        LambdaUpdateWrapper<Goods> update = Wrappers.lambdaUpdate(Goods.class)
                .set(Goods::getStatus, bo.getStatus())
                .set(Goods::getUpdateTime, LocalDateTime.now())
                .eq(Goods::getId, bo.getId());
        if (Objects.nonNull(bo.getBusinessCode()) && !bo.getBusinessCode().isBlank()) {
            update.eq(Goods::getBusinessCode, bo.getBusinessCode());
        }
        if (goodsMapper.update(null, update) <= 0) {
            throw new BizRuntimeException(BizErrors.E23110001);
        }
        return MapstructUtils.convert(goodsMapper.selectById(bo.getId()), GoodsVO.class);
    }

    /**
     * 按业务编码与主键删除奖品定义，避免跨业务误删。
     *
     * @param businessCode 业务编码，必填，不能为空
     * @param goodsId     奖品定义主键（pw_goods.id）
     */
    @Override
    public void deleteByBusinessCodeAndId(String businessCode, Long goodsId) {
        Condition.checkNotBlank(businessCode, BizErrors.E23000008);
        Condition.checkNotNull(goodsId, BizErrors.E23000005);
        if (goodsMapper.deleteByBusinessCodeAndId(businessCode, goodsId) <= 0) {
            throw new BizRuntimeException(BizErrors.E23110001);
        }
    }

    /**
     * 校验奖品类型、发放数量与状态字段的合法性。
     *
     * @param bo         奖品入参
     * @param requireType 创建场景要求类型必填
     */
    private void validateGoodsFields(GoodsBO bo, boolean requireType) {
        // 奖品类型由 GoodsTypeEnum 强约束，无需再维护字符串白名单；仅需校验必填
        if (requireType) {
            Condition.checkNotNull(bo.getGoodsType(), BizErrors.E23000003.errorCode(), "奖品类型不能为空");
        }
        if (Objects.nonNull(bo.getGoodsValue())) {
            Condition.checkTrue(bo.getGoodsValue() > 0, BizErrors.E23000003.errorCode(), "发放数量必须大于 0");
        }
        if (Objects.nonNull(bo.getStatus())) {
            Condition.checkTrue(bo.getStatus() == 0 || bo.getStatus() == 1,
                    BizErrors.E23000003.errorCode(), "奖品状态值不合法，仅支持 0-禁用、1-启用");
        }
    }
}
