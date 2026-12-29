package com.tothefor.relation.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.relation.bo.RelationActivityBO;
import com.tothefor.relation.bo.RelationBO;
import com.tothefor.relation.entity.Relation;
import com.tothefor.relation.entity.RelationActivity;
import com.tothefor.relation.mapper.RelationActivityMapper;
import com.tothefor.relation.mapper.RelationMapper;
import com.tothefor.relation.service.impl.RelationServiceImpl;
import com.tothefor.relation.vo.RelationActivityVO;
import com.tothefor.relation.vo.RelationCountVO;
import com.tothefor.relation.vo.RelationVO;
import com.tothefor.transaction.api.TransactionApi;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 关联组件服务单元测试 */
@ExtendWith(MockitoExtension.class)
class RelationServiceTest {

    private static final String BIZ = "tothefor";
    private static final String CODE = "C00000001";

    @BeforeAll
    static void initLambdaCache() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, RelationActivity.class);
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, Relation.class);
    }

    @Mock
    private RelationActivityMapper relationActivityMapper;
    @Mock
    private RelationMapper relationMapper;
    @Mock
    private TransactionApi transactionApi;

    private RelationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RelationServiceImpl(relationActivityMapper, relationMapper, transactionApi);
    }

    private RelationActivity activity() {
        RelationActivity entity = new RelationActivity();
        entity.setId(1L);
        entity.setBusinessCode(BIZ);
        entity.setRelationCode(CODE);
        entity.setActivityName("好友");
        entity.setDescription("# 好友组件介绍");
        entity.setStatus(1);
        return entity;
    }

    @Test
    @DisplayName("创建关联组件：自动生成 C 前缀编码并保留 Markdown 源码")
    void createActivityGeneratesCode() {
        RelationActivityBO bo = new RelationActivityBO();
        bo.setBusinessCode(BIZ);
        bo.setActivityName("好友");
        bo.setDescription("# 好友组件介绍\n\n- 支持备注");
        when(relationActivityMapper.insert(ArgumentMatchers.<RelationActivity>any())).thenReturn(1);

        assertEquals(1, service.createActivity(bo));
        ArgumentCaptor<RelationActivity> captor = ArgumentCaptor.forClass(RelationActivity.class);
        verify(relationActivityMapper).insert(captor.capture());
        RelationActivity saved = captor.getValue();
        assertTrue(saved.getRelationCode().startsWith("C"));
        assertEquals(9, saved.getRelationCode().length());
        assertEquals(bo.getDescription(), saved.getDescription());
        assertEquals(1, saved.getStatus());
    }

    @Test
    @DisplayName("创建关联组件：组件编码重复时拒绝")
    void createActivityRejectsDuplicateCode() {
        RelationActivityBO bo = new RelationActivityBO();
        bo.setBusinessCode(BIZ);
        bo.setRelationCode(CODE);
        bo.setActivityName("好友");
        when(relationActivityMapper.selectByBusinessCodeAndRelationCode(BIZ, CODE)).thenReturn(activity());

        assertThrows(BizRuntimeException.class, () -> service.createActivity(bo));
        verify(relationActivityMapper, never()).insert(ArgumentMatchers.<RelationActivity>any());
    }

    @Test
    @DisplayName("更新关联组件：显式置空介绍与时间窗")
    void updateActivityClearsNullableFields() {
        RelationActivityBO bo = new RelationActivityBO();
        bo.setId(1L);
        bo.setActivityName("好友组件");
        when(relationActivityMapper.selectById(1L)).thenReturn(activity());
        when(relationActivityMapper.updateActivity(eq(BIZ), eq(CODE), eq(1L), eq("好友组件"),
                isNull(), isNull(), isNull(), eq(1), any(LocalDateTime.class))).thenReturn(1);

        assertEquals(1, service.updateActivity(bo));
        verify(relationActivityMapper).updateActivity(eq(BIZ), eq(CODE), eq(1L), eq("好友组件"),
                isNull(), isNull(), isNull(), eq(1), any(LocalDateTime.class));
    }

    @Test
    @DisplayName("删除关联组件：事务内先清理关系记录再删组件")
    void deleteActivityCleansRelations() {
        when(transactionApi.execute(any(TransactionCallback.class)))
                .thenAnswer(inv -> ((TransactionCallback<?>) inv.getArgument(0)).doInTransaction(null));
        when(relationActivityMapper.selectById(1L)).thenReturn(activity());
        when(relationActivityMapper.deleteActivity(BIZ, CODE, 1L)).thenReturn(1);

        assertTrue(service.deleteActivity(BIZ, 1L));
        var inOrder = inOrder(relationMapper, relationActivityMapper);
        inOrder.verify(relationMapper).deleteByRelationCode(BIZ, CODE);
        inOrder.verify(relationActivityMapper).deleteActivity(BIZ, CODE, 1L);
    }

    @Test
    @DisplayName("创建关联关系：活动有效且无重复时写入")
    void createRelationOk() {
        RelationBO bo = relationBo("u1", "u2");
        when(relationActivityMapper.selectActiveByBusinessCodeAndRelationCode(BIZ, CODE)).thenReturn(activity());
        when(relationMapper.insert(ArgumentMatchers.<Relation>any())).thenReturn(1);

        assertEquals(1, service.createRelation(bo));
        ArgumentCaptor<Relation> captor = ArgumentCaptor.forClass(Relation.class);
        verify(relationMapper).insert(captor.capture());
        assertEquals("u1", captor.getValue().getUserId());
        assertEquals("u2", captor.getValue().getTargetUserId());
        assertEquals(1, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("创建关联关系：组件未在有效期内时拒绝")
    void createRelationRequiresActiveActivity() {
        when(relationActivityMapper.selectActiveByBusinessCodeAndRelationCode(BIZ, CODE)).thenReturn(null);
        assertThrows(BizRuntimeException.class, () -> service.createRelation(relationBo("u1", "u2")));
        verify(relationMapper, never()).insert(ArgumentMatchers.<Relation>any());
    }

    @Test
    @DisplayName("创建关联关系：禁止自关联与重复关联")
    void createRelationRejectsSelfAndDuplicate() {
        when(relationActivityMapper.selectActiveByBusinessCodeAndRelationCode(BIZ, CODE)).thenReturn(activity());
        assertThrows(BizRuntimeException.class, () -> service.createRelation(relationBo("u1", "u1")));

        when(relationMapper.selectPair(BIZ, CODE, "u1", "u2")).thenReturn(new Relation());
        assertThrows(BizRuntimeException.class, () -> service.createRelation(relationBo("u1", "u2")));
        verify(relationMapper, never()).insert(ArgumentMatchers.<Relation>any());
    }

    @Test
    @DisplayName("查询与判断关联关系")
    void queryRelations() {
        when(relationMapper.existsPair(BIZ, CODE, "u1", "u2")).thenReturn(1);
        assertTrue(service.hasRelation(BIZ, CODE, "u1", "u2"));

        Relation relation = new Relation();
        relation.setBusinessCode(BIZ);
        relation.setRelationCode(CODE);
        relation.setUserId("u1");
        relation.setTargetUserId("u2");
        relation.setStatus(1);
        when(relationMapper.selectByUser(BIZ, CODE, "u1", 1)).thenReturn(List.of(relation));
        List<RelationVO> list = service.listRelations(BIZ, CODE, "u1");
        assertEquals(1, list.size());
        assertEquals("u2", list.get(0).getTargetUserId());

        when(relationMapper.deletePair(BIZ, CODE, "u1", "u2")).thenReturn(1);
        assertEquals(1, service.deleteRelation(BIZ, CODE, "u1", "u2"));

        when(relationMapper.selectByUser(BIZ, CODE, null, 1)).thenReturn(List.of(relation));
        assertEquals(1, service.listRelations(BIZ, CODE, "  ").size());
    }

    @Test
    @DisplayName("统计用户发起与目标方向的关联数")
    void countByUser() {
        RelationCountVO count = new RelationCountVO();
        count.setSourceCount(3);
        count.setTargetCount(5);
        when(relationMapper.countByUser(BIZ, CODE, "u1")).thenReturn(count);

        RelationCountVO result = service.countByUser(BIZ, CODE, " u1 ");
        assertEquals(3, result.getSourceCount());
        assertEquals(5, result.getTargetCount());
        assertThrows(BizRuntimeException.class, () -> service.countByUser(BIZ, CODE, ""));
    }

    @Test
    @DisplayName("查询生效关联组件：返回 VO")
    void getActiveActivity() {
        when(relationActivityMapper.selectActiveByBusinessCodeAndRelationCode(BIZ, CODE)).thenReturn(activity());
        RelationActivityVO vo = service.getActiveActivity(BIZ, CODE);
        assertEquals(CODE, vo.getRelationCode());
        assertEquals("# 好友组件介绍", vo.getDescription());
    }

    private static RelationBO relationBo(String userId, String targetUserId) {
        RelationBO bo = new RelationBO();
        bo.setBusinessCode(BIZ);
        bo.setRelationCode(CODE);
        bo.setUserId(userId);
        bo.setTargetUserId(targetUserId);
        return bo;
    }
}
