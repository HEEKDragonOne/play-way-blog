package com.tothefor.relation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.relation.entity.Relation;
import com.tothefor.relation.vo.RelationCountVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户关联关系 Mapper */
public interface RelationMapper extends BaseMapper<Relation> {

    /** 按用户对查询关联记录 */
    Relation selectPair(@Param("businessCode") String businessCode,
                        @Param("relationCode") String relationCode,
                        @Param("userId") String userId,
                        @Param("targetUserId") String targetUserId);

    /** 判断用户对是否已存在有效关联，返回大于 0 表示存在 */
    int existsPair(@Param("businessCode") String businessCode,
                   @Param("relationCode") String relationCode,
                   @Param("userId") String userId,
                   @Param("targetUserId") String targetUserId);

    /** 查询关联记录（userId 为空查组件全部，非空含其作为目标用户的记录） */
    List<Relation> selectByUser(@Param("businessCode") String businessCode,
                               @Param("relationCode") String relationCode,
                               @Param("userId") String userId,
                               @Param("status") Integer status);

    /** 删除指定用户对关联记录 */
    int deletePair(@Param("businessCode") String businessCode,
                   @Param("relationCode") String relationCode,
                   @Param("userId") String userId,
                   @Param("targetUserId") String targetUserId);

    /** 删除关联组件下的全部关系记录 */
    int deleteByRelationCode(@Param("businessCode") String businessCode,
                             @Param("relationCode") String relationCode);

    /** 统计用户作为发起方与目标方的有效关联数 */
    RelationCountVO countByUser(@Param("businessCode") String businessCode,
                                @Param("relationCode") String relationCode,
                                @Param("userId") String userId);
}
