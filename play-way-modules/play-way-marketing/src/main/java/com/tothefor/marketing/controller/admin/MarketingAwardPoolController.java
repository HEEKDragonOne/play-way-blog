package com.tothefor.marketing.controller.admin;

import com.tothefor.award.bo.AwardPoolBO;
import com.tothefor.award.bo.AwardRuleBO;
import com.tothefor.award.vo.AwardPoolVO;
import com.tothefor.award.vo.AwardRuleVO;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.marketing.service.MarketingAwardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台奖池管理接口：业务编码统一由服务端填充为默认项目编码，前端无需传入。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@RestController
@RequestMapping("/api/admin/marketing/pools")
@RequiredArgsConstructor
public class MarketingAwardPoolController {

    private final MarketingAwardService marketingAwardService;

    /**
     * 查询奖池列表（含已禁用），支持按名称/编码关键字与状态由后端筛选。
     *
     * @param keyword 关键字，可选
     * @param status  状态：1-启用，0-禁用，可选
     * @return 奖池列表
     */
    @GetMapping("/list")
    public List<AwardPoolVO> list(@RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status) {
        return marketingAwardService.listPools(keyword, status);
    }

    /**
     * 按主键查询奖池。
     *
     * @param poolId 奖池主键
     * @return 奖池信息
     */
    @GetMapping("/{poolId}")
    public AwardPoolVO get(@PathVariable Long poolId) {
        return marketingAwardService.getPool(poolId);
    }

    /**
     * 新增奖池，自动加入系统默认谢谢参与规则。
     *
     * @param bo 奖池入参
     * @return 创建后的奖池
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public AwardPoolVO create(@RequestBody AwardPoolBO bo) {
        return marketingAwardService.createPool(bo);
    }

    /**
     * 编辑奖池。
     *
     * @param poolId 奖池主键
     * @param bo     奖池入参
     * @return 更新后的奖池
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{poolId}")
    public AwardPoolVO update(@PathVariable Long poolId, @RequestBody AwardPoolBO bo) {
        return marketingAwardService.updatePool(poolId, bo);
    }

    /**
     * 启用或禁用奖池。
     *
     * @param poolId 奖池主键
     * @param status 目标状态：1-启用，0-禁用
     * @return 状态变更后的奖池
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{poolId}/status/{status}")
    public AwardPoolVO changeStatus(@PathVariable Long poolId, @PathVariable Integer status) {
        return marketingAwardService.changePoolStatus(poolId, status);
    }

    /**
     * 删除奖池，并级联清理该奖池下的全部规则；历史发奖记录保留。
     *
     * @param poolId 奖池主键
     * @return 删除成功返回 true
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{poolId}")
    public boolean delete(@PathVariable Long poolId) {
        return marketingAwardService.deletePool(poolId);
    }

    /**
     * 查询奖池下的全部规则（含系统默认谢谢参与兜底项与动态概率）。
     *
     * @param poolId 奖池主键
     * @return 规则列表
     */
    @GetMapping("/{poolId}/rules")
    public List<AwardRuleVO> listRules(@PathVariable Long poolId) {
        return marketingAwardService.listRules(poolId);
    }

    /**
     * 给奖池添加奖品规则。
     *
     * @param poolId 奖池主键
     * @param bo     规则入参
     * @return 添加后的规则
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/{poolId}/rules")
    public AwardRuleVO addRule(@PathVariable Long poolId, @RequestBody AwardRuleBO bo) {
        return marketingAwardService.addRule(poolId, bo);
    }

    /**
     * 更新奖品规则（概率、状态、数量限制与保底抽奖次数）。
     *
     * @param ruleId 规则主键
     * @param bo     规则入参
     * @return 更新后的规则
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/rules/{ruleId}")
    public AwardRuleVO updateRule(@PathVariable Long ruleId, @RequestBody AwardRuleBO bo) {
        return marketingAwardService.updateRule(ruleId, bo);
    }

    /**
     * 删除奖品规则，系统兜底规则不可删除。
     *
     * @param ruleId 规则主键
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/rules/{ruleId}")
    public void deleteRule(@PathVariable Long ruleId) {
        marketingAwardService.deleteRule(ruleId);
    }

    /**
     * 按奖池概率试抽一条规则，仅预览，不扣库存、不发奖。
     *
     * @param poolId 奖池主键
     * @return 抽中的规则
     */
    @PostMapping("/{poolId}/try-draw")
    public AwardRuleVO tryDraw(@PathVariable Long poolId) {
        return marketingAwardService.tryDraw(poolId);
    }
}
