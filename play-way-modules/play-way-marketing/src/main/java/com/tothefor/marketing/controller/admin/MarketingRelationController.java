package com.tothefor.marketing.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.marketing.service.MarketingRelationService;
import com.tothefor.marketing.vo.MarketingRelationVO;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.vo.RelationActivityVO;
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

/** 后台关联组件管理接口 */
@RestController
@RequestMapping("/api/admin/marketing/relations")
@RequiredArgsConstructor
public class MarketingRelationController {

    private final MarketingRelationService marketingRelationService;

    /** 查询关联组件列表 */
    @GetMapping("/list")
    public List<RelationActivityVO> list(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status) {
        return marketingRelationService.listActivities(keyword, status);
    }

    /** 按主键查询关联组件 */
    @GetMapping("/{activityId}")
    public RelationActivityVO get(@PathVariable Long activityId) {
        return marketingRelationService.getActivity(activityId);
    }

    /** 新建关联组件，组件编码自动生成 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public int create(@RequestBody RelationActivityBO bo) {
        return marketingRelationService.createActivity(bo);
    }

    /** 编辑关联组件 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping
    public int update(@RequestBody RelationActivityBO bo) {
        return marketingRelationService.updateActivity(bo);
    }

    /** 启用或禁用关联组件 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{activityId}/status/{status}")
    public int changeStatus(@PathVariable Long activityId, @PathVariable Integer status) {
        return marketingRelationService.changeActivityStatus(activityId, status);
    }

    /** 删除关联组件，并级联清理其下关系记录 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{activityId}")
    public boolean delete(@PathVariable Long activityId) {
        return marketingRelationService.deleteActivity(activityId);
    }

    /** 查询关联组件下的用户关联关系 */
    @GetMapping("/{activityId}/relations")
    public List<MarketingRelationVO> listRelations(@PathVariable Long activityId,
                                          @RequestParam(required = false) String userId) {
        return marketingRelationService.listRelations(activityId, userId);
    }

    /** 解除指定用户对的关系 */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{activityId}/relations")
    public int deleteRelation(@PathVariable Long activityId,
                              @RequestParam String userId,
                              @RequestParam String targetUserId) {
        return marketingRelationService.deleteRelation(activityId, userId, targetUserId);
    }
}
