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

/** 后台奖池管理接口 */
@RestController
@RequestMapping("/api/admin/marketing/pools")
@RequiredArgsConstructor
public class MarketingAwardPoolController {

    private final MarketingAwardService marketingAwardService;

    /**
     * 查询奖池列表
     *
     * @param keyword 关键字，可选
     * @param status  状态：1-启用，0-禁用，可选
     */
    @GetMapping("/list")
    public List<AwardPoolVO> list(@RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status) {
        return marketingAwardService.listPools(keyword, status);
    }

    /**
     * 按主键查询奖池
     *
     * @param poolId 奖池主键
     */
    @GetMapping("/{poolId}")
    public AwardPoolVO get(@PathVariable Long poolId) {
        return marketingAwardService.getPool(poolId);
    }

    /**
     * 新增奖池，自动加入系统默认谢谢参与规则
     *
     * @param bo 奖池入参
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public AwardPoolVO create(@RequestBody AwardPoolBO bo) {
        return marketingAwardService.createPool(bo);
    }

    /**
     * 编辑奖池
     *
     * @param bo 奖池入参
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping
    public int update(@RequestBody AwardPoolBO bo) {
        return marketingAwardService.updatePool(bo);
    }

    /**
     * 启用或禁用奖池
     *
     * @param poolId 奖池主键
     * @param status 目标状态：1-启用，0-禁用
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{poolId}/status/{status}")
    public int changeStatus(@PathVariable Long poolId, @PathVariable Integer status) {
        return marketingAwardService.changePoolStatus(poolId, status);
    }

    /**
     * 删除奖池，并级联清理该奖池下的全部规则
     *
     * @param poolId 奖池主键
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{poolId}")
    public boolean delete(@PathVariable Long poolId) {
        return marketingAwardService.deletePool(poolId);
    }

    /**
     * 查询奖池下的全部规则
     *
     * @param poolId 奖池主键
     */
    @GetMapping("/{poolId}/rules")
    public List<AwardRuleVO> listRules(@PathVariable Long poolId) {
        return marketingAwardService.listRules(poolId);
    }

    /**
     * 给奖池添加奖品规则
     *
     * @param poolId 奖池主键
     * @param bo     规则入参
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/{poolId}/rules")
    public AwardRuleVO addRule(@PathVariable Long poolId, @RequestBody AwardRuleBO bo) {
        return marketingAwardService.addRule(poolId, bo);
    }

    /**
     * 更新奖品规则
     *
     * @param bo 规则入参
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/rules")
    public AwardRuleVO updateRule(@RequestBody AwardRuleBO bo) {
        return marketingAwardService.updateRule(bo);
    }

    /**
     * 删除奖品规则，系统兜底规则不可删除
     *
     * @param ruleId 规则主键
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/rules/{ruleId}")
    public void deleteRule(@PathVariable Long ruleId) {
        marketingAwardService.deleteRule(ruleId);
    }

    /**
     * 按奖池概率试抽一条规则，仅预览，不扣库存、不发奖
     *
     * @param poolId 奖池主键
     */
    @PostMapping("/{poolId}/try-draw")
    public AwardRuleVO tryDraw(@PathVariable Long poolId) {
        return marketingAwardService.tryDraw(poolId);
    }
}
