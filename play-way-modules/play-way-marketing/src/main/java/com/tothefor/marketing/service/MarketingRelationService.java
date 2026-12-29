package com.tothefor.marketing.service;

import com.tothefor.marketing.vo.MarketingRelationVO;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.vo.RelationActivityVO;

import java.util.List;

/** 后台关联组件管理服务 */
public interface MarketingRelationService {

    /** 按名称或编码关键字与状态筛选当前项目下的关联组件 */
    List<RelationActivityVO> listActivities(String keyword, Integer status);

    /** 按主键查询当前项目下的关联组件 */
    RelationActivityVO getActivity(Long activityId);

    /** 新建关联组件，业务编码由后端固定，组件编码自动生成 */
    int createActivity(RelationActivityBO bo);

    /** 更新当前项目下的关联组件 */
    int updateActivity(RelationActivityBO bo);

    /** 启用或禁用当前项目下的关联组件 */
    int changeActivityStatus(Long activityId, Integer status);

    /** 删除当前项目下的关联组件，并级联清理其下关系记录 */
    boolean deleteActivity(Long activityId);

    /** 查询关联组件下的用户关联关系（含双方昵称），userId 为空查全部 */
    List<MarketingRelationVO> listRelations(Long activityId, String userId);

    /** 解除指定用户对在当前项目关联组件下的关系 */
    int deleteRelation(Long activityId, String userId, String targetUserId);
}
