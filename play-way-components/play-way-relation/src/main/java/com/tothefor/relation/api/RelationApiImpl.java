package com.tothefor.relation.api;

import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.bo.RelationBO;
import com.tothefor.relation.service.RelationService;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationCountVO;
import com.tothefor.relation.vo.RelationVO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/** 关联组件 API 默认实现 */
@Service
public class RelationApiImpl implements RelationApi {

    @Resource
    private RelationService relationService;

    @Override
    public RelationActivityVO getActiveActivity(String businessCode, String relationCode) {
        return relationService.getActiveActivity(businessCode, relationCode);
    }

    @Override
    public RelationActivityVO getActivityById(Long activityId) {
        return relationService.getActivityById(activityId);
    }

    @Override
    public List<RelationActivityVO> listActivities(String businessCode, String keyword, Integer status) {
        return relationService.listActivities(businessCode, keyword, status);
    }

    @Override
    public int createActivity(RelationActivityBO bo) {
        return relationService.createActivity(bo);
    }

    @Override
    public int updateActivity(RelationActivityBO bo) {
        return relationService.updateActivity(bo);
    }

    @Override
    public int updateStatus(Long id, Integer status) {
        return relationService.updateStatus(id, status);
    }

    @Override
    public boolean deleteActivity(String businessCode, Long activityId) {
        return relationService.deleteActivity(businessCode, activityId);
    }

    @Override
    public int createRelation(RelationBO bo) {
        return relationService.createRelation(bo);
    }

    @Override
    public int deleteRelation(String businessCode, String relationCode, String userId, String targetUserId) {
        return relationService.deleteRelation(businessCode, relationCode, userId, targetUserId);
    }

    @Override
    public boolean hasRelation(String businessCode, String relationCode, String userId, String targetUserId) {
        return relationService.hasRelation(businessCode, relationCode, userId, targetUserId);
    }

    @Override
    public List<RelationVO> listRelations(String businessCode, String relationCode, String userId) {
        return relationService.listRelations(businessCode, relationCode, userId);
    }

    @Override
    public RelationCountVO countByUser(String businessCode, String relationCode, String userId) {
        return relationService.countByUser(businessCode, relationCode, userId);
    }
}
