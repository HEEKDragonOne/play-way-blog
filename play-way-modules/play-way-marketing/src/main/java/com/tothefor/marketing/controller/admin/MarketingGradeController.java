package com.tothefor.marketing.controller.admin;

import com.tothefor.award.vo.AwardRuleOptionVO;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.grade.bo.GradeActivityBO;
import com.tothefor.grade.bo.GradeLevelBO;
import com.tothefor.grade.vo.GradeActivityVO;
import com.tothefor.grade.vo.GradeLevelVO;
import com.tothefor.marketing.service.MarketingGradeService;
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
 * 后台等级组件管理接口：业务编码统一由服务端填充为默认项目编码，组件编码由后端自动生成。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@RestController
@RequestMapping("/api/admin/marketing/grades")
@RequiredArgsConstructor
public class MarketingGradeController {

    private final MarketingGradeService marketingGradeService;

    /**
     * 查询等级活动列表（含已禁用），支持按活动名称/组件编码关键字与状态由后端筛选。
     *
     * @param keyword 关键字，可选
     * @param status  状态：1-启用，0-禁用，可选
     * @return 等级活动列表
     */
    @GetMapping("/list")
    public List<GradeActivityVO> list(@RequestParam(required = false) String keyword,
                                      @RequestParam(required = false) Integer status) {
        return marketingGradeService.listActivities(keyword, status);
    }

    /**
     * 按主键查询等级活动。
     *
     * @param activityId 活动主键
     * @return 等级活动
     */
    @GetMapping("/{activityId}")
    public GradeActivityVO get(@PathVariable Long activityId) {
        return marketingGradeService.getActivity(activityId);
    }

    /**
     * 新建等级活动，自动生成等级组件编码。
     *
     * @param bo 活动入参
     * @return 创建后的等级活动
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public GradeActivityVO create(@RequestBody GradeActivityBO bo) {
        return marketingGradeService.createActivity(bo);
    }

    /**
     * 编辑等级活动。
     *
     * @param activityId 活动主键
     * @param bo         活动入参
     * @return 更新后的等级活动
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{activityId}")
    public GradeActivityVO update(@PathVariable Long activityId, @RequestBody GradeActivityBO bo) {
        return marketingGradeService.updateActivity(activityId, bo);
    }

    /**
     * 启用或禁用等级活动。
     *
     * @param activityId 活动主键
     * @param status     目标状态：1-启用，0-禁用
     * @return 状态变更后的等级活动
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{activityId}/status/{status}")
    public GradeActivityVO changeStatus(@PathVariable Long activityId, @PathVariable Integer status) {
        return marketingGradeService.changeActivityStatus(activityId, status);
    }

    /**
     * 删除等级活动，并级联清理等级项与用户等级记录。
     *
     * @param activityId 活动主键
     * @return 删除成功返回 true
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{activityId}")
    public boolean delete(@PathVariable Long activityId) {
        return marketingGradeService.deleteActivity(activityId);
    }

    /**
     * 查询等级活动下的全部等级项（按等级 ID 升序）。
     *
     * @param activityId 活动主键
     * @return 等级项列表
     */
    @GetMapping("/{activityId}/levels")
    public List<GradeLevelVO> listLevels(@PathVariable Long activityId) {
        return marketingGradeService.listLevels(activityId);
    }

    /**
     * 给等级活动添加等级项。
     *
     * @param activityId 活动主键
     * @param bo         等级项入参
     * @return 添加后的等级项
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/{activityId}/levels")
    public GradeLevelVO addLevel(@PathVariable Long activityId, @RequestBody GradeLevelBO bo) {
        return marketingGradeService.addLevel(activityId, bo);
    }

    /**
     * 更新等级项（名称、编码、所需经验与升级奖励规则）。
     *
     * @param levelId 等级项主键
     * @param bo      等级项入参
     * @return 更新后的等级项
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/levels/{levelId}")
    public GradeLevelVO updateLevel(@PathVariable Long levelId, @RequestBody GradeLevelBO bo) {
        return marketingGradeService.updateLevel(levelId, bo);
    }

    /**
     * 删除等级项。
     *
     * @param levelId 等级项主键
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/levels/{levelId}")
    public void deleteLevel(@PathVariable Long levelId) {
        marketingGradeService.deleteLevel(levelId);
    }

    /**
     * 远程搜索可作为升级奖励的奖池规则（默认最多返回 10 条，仅查询启用奖池下的启用用户规则）
     *
     * @param keyword 奖池名 / 道具名 / 规则编码 / 道具编码关键字，可为空
     * @param limit   最多返回条数，默认 10
     * @return 规则候选项列表
     */
    @GetMapping("/award-rules")
    public List<AwardRuleOptionVO> searchAwardRules(@RequestParam(required = false) String keyword,
                                                    @RequestParam(defaultValue = "10") int limit) {
        return marketingGradeService.searchAwardRules(keyword, limit);
    }
}
