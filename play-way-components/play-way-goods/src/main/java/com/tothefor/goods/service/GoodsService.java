package com.tothefor.goods.service;

import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.vo.GoodsVO;

import java.util.List;

/** 奖品定义服务接口 */
public interface GoodsService {

    /**
     * 创建奖品定义
     *
     * @param bo 奖品定义信息，businessCode 必填，goodsCode 由后端生成
     */
    GoodsVO createGoods(GoodsBO bo);

    /**
     * 按表主键 pw_goods.id 查询奖品定义
     *
     * @param goodsId 奖品定义主键
     */
    GoodsVO getById(Long goodsId);

    /**
     * 按业务编码与 id 全量更新奖品定义，可空字段传 null 即置空
     *
     * @param bo 奖品更新信息，businessCode 指定所属业务，id 指定要更新的奖品主键
     */
    int updateGoods(GoodsBO bo);

    /**
     * 按业务编码与奖品编码查询奖品定义
     *
     * @param businessCode 业务编码
     * @param goodsCode    奖品编码
     */
    GoodsVO getByCode(String businessCode, String goodsCode);

    /**
     * 查询指定业务下的全部奖品定义
     *
     * @param businessCode 业务编码
     */
    List<GoodsVO> listAllByBusinessCode(String businessCode);

    /**
     * 按业务编码、名称/编码/描述关键字与状态筛选奖品定义
     *
     * @param businessCode 业务编码
     * @param keyword      名称/编码/描述关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     */
    List<GoodsVO> listGoodsByCondition(String businessCode, String keyword, Integer status);

    /**
     * 按主键直接更新奖品状态与更新时间
     *
     * @param id     奖品定义主键
     * @param status 目标状态：1-启用，0-禁用
     */
    int updateStatus(Long id, Integer status);

    /**
     * 按主键删除奖品定义
     *
     * @param goodsId 奖品定义主键
     */
    void deleteById(Long goodsId);
}
