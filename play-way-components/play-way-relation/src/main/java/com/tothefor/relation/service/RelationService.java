package com.tothefor.relation.service;

import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.bo.RelationBO;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationCountVO;
import com.tothefor.relation.vo.RelationVO;

import java.util.List;

/** 关联组件服务 */
public interface RelationService {

    /** 查询启用中且在有效期内的关联组件 */
    RelationActivityVO getActiveActivity(String businessCode, String relationCode);

    /** 按主键查询关联组件 */
    RelationActivityVO getActivityById(Long activityId);

    /** 按业务编码、关键字与状态筛选关联组件 */
    List<RelationActivityVO> listActivities(String businessCode, String keyword, Integer status);

    /** 创建关联组件，relationCode 为空时自动生成 */
    int createActivity(RelationActivityBO bo);

    /** 更新关联组件，业务编码与组件编码沿用原值 */
    int updateActivity(RelationActivityBO bo);

    /** 按主键更新关联组件状态 */
    int updateStatus(Long id, Integer status);

    /** 删除关联组件并清理其下关系记录 */
    boolean deleteActivity(String businessCode, Long activityId);

    /** 创建用户关联关系 */
    int createRelation(RelationBO bo);

    /** 删除指定方向的用户关联关系 */
    int deleteRelation(String businessCode, String relationCode, String userId, String targetUserId);

    /** 判断指定方向是否存在有效关联 */
    boolean hasRelation(String businessCode, String relationCode, String userId, String targetUserId);

    /** 查询有效关联记录（userId 为空查组件全部，非空含其作为目标用户的记录） */
    List<RelationVO> listRelations(String businessCode, String relationCode, String userId);

    /** 统计用户作为发起方与目标方的有效关联数 */
    RelationCountVO countByUser(String businessCode, String relationCode, String userId);
}
