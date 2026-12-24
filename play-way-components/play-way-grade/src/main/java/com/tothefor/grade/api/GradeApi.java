package com.tothefor.grade.api;

import com.tothefor.grade.service.GradeService;
import com.tothefor.grade.vo.GradeResultVO;

/**
 * 等级模块对外 API，继承等级服务全部查询、升级与管理配置能力，
 * 并额外提供单次升级与跨级升级两个便捷入口。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GradeApi extends GradeService {

    /**
     * 提交经验值，单次最多提升一级。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @param score        经验值增量，必须大于 0
     * @return 升级后的等级查询结果
     */
    GradeResultVO submitScore(String businessCode, String userId, long score);

    /**
     * 提交经验值，可连续跨越多个等级直至达到经验门槛对应的最高等级。
     *
     * @param businessCode 业务编码
     * @param userId       用户 ID，不能为空
     * @param score        经验值增量，必须大于 0
     * @return 升级后的等级查询结果
     */
    GradeResultVO submitScoreUpgradeAll(String businessCode, String userId, long score);
}
