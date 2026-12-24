package com.tothefor.award.service;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardPoolStatusBO;
import com.tothefor.award.vo.AwardPoolVO;

import java.util.List;

/**
 * 奖池服务
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface AwardPoolService {

    /**
     * 创建奖池，编码为空时自动生成，并默认写入一条谢谢参与兜底规则
     *
     * @param bo 奖池信息
     * @return 创建后的奖池
     */
    AwardPoolVO createPool(AwardPoolBO bo);

    /**
     * 更新奖池，业务编码、奖池编码与创建时间沿用原值
     *
     * @param bo 奖池更新信息，id 必填
     * @return 更新后的奖池
     */
    AwardPoolVO updatePool(AwardPoolBO bo);

    /**
     * 按 id 查询奖池
     *
     * @param poolId 奖池 id
     * @return 奖池，不存在时抛异常
     */
    AwardPoolVO getById(Long poolId);

    /**
     * 按业务编码与奖池编码查询奖池
     *
     * @param businessCode 业务编码
     * @param poolCode    奖池编码
     * @return 奖池，不存在时抛异常
     */
    AwardPoolVO getByCode(String businessCode, String poolCode);

    /**
     * 查询业务下的全部启用奖池
     *
     * @param businessCode 业务编码
     * @return 奖池列表
     */
    List<AwardPoolVO> listByBusinessCode(String businessCode);

    /**
     * 查询业务下的全部奖池（含已禁用），供后台管理使用
     *
     * @param businessCode 业务编码
     * @return 奖池列表
     */
    List<AwardPoolVO> listAllByBusinessCode(String businessCode);

    /**
     * 按业务编码、名称/编码关键字与状态筛选奖池
     *
     * @param businessCode 业务编码
     * @param keyword      名称或编码关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     * @return 奖池列表
     */
    List<AwardPoolVO> listPoolsByCondition(String businessCode, String keyword, Integer status);

    /**
     * 启用或禁用奖池
     *
     * @param bo 状态变更信息，poolId 与目标状态必填
     * @return 状态变更后的奖池
     */
    AwardPoolVO changeStatus(AwardPoolStatusBO bo);

    /**
     * 删除奖池，并级联清理该奖池下的全部规则；历史发奖记录保留
     *
     * @param poolId 奖池 id
     * @return 删除成功返回 true
     */
    boolean deletePool(Long poolId);
}
