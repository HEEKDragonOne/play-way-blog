package com.tothefor.goods.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.goods.enums.GoodsTypeEnum;
import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.entity.Goods;
import com.tothefor.goods.mapper.GoodsMapper;
import com.tothefor.goods.service.impl.GoodsServiceImpl;
import com.tothefor.goods.vo.GoodsVO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 覆盖 goods 模块 GoodsService 的奖品定义创建、编码生成与查询/状态变更逻辑
 *
 * @author DragonOne
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GoodsServiceTest {

    /** 测试用业务编码 */
    private static final String BIZ = "biz-001";

    @BeforeAll
    static void initLambdaCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Goods.class);
    }

    /** 奖品定义数据访问接口模拟对象 */
    @Mock
    private GoodsMapper goodsMapper;

    /** 被测服务，由 Mockito 注入模拟依赖 */
    @InjectMocks
    private GoodsServiceImpl goodsService;

    /** Service 层入参为 BO */
    private GoodsBO goodsBO() {
        GoodsBO bo = new GoodsBO();
        bo.setBusinessCode(BIZ);
        bo.setGoodsCode("points_10");
        bo.setGoodsName("10积分");
        bo.setGoodsType(GoodsTypeEnum.POINTS);
        bo.setGoodsValue(10L);
        bo.setIcon("icon.png");
        bo.setIconUnclaimed("unclaimed.png");
        bo.setIconClaimed("claimed.png");
        bo.setIconPending("pending.png");
        bo.setStatus(1);
        return bo;
    }

    /** 奖品创建场景：必填校验与创建结果 */
    @Nested
    @DisplayName("创建奖品定义")
    class CreateTests {

        @Test
        @DisplayName("正常创建")
        void testCreate() {
            when(goodsMapper.insert(any(Goods.class))).thenReturn(1);

            GoodsVO created = goodsService.createGoods(goodsBO());

            assertNotNull(created);
            assertEquals(1, created.getStatus().intValue());
            assertEquals(GoodsTypeEnum.POINTS, created.getGoodsType());
            verify(goodsMapper).insert(any(Goods.class));
        }

        @Test
        @DisplayName("名称为空 → 拒绝")
        void testBlankName() {
            GoodsBO bo = goodsBO();
            bo.setGoodsName("");
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
        }

        @Test
        @DisplayName("businessCode 为空串 → 拒绝，不允许空值表示全部业务")
        void testBlankBusinessCode() {
            GoodsBO bo = goodsBO();
            bo.setBusinessCode("");
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
            verify(goodsMapper, never()).insert(any(Goods.class));
        }

        @Test
        @DisplayName("businessCode 为 null → 拒绝")
        void testNullBusinessCode() {
            GoodsBO bo = goodsBO();
            bo.setBusinessCode(null);
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
            verify(goodsMapper, never()).insert(any(Goods.class));
        }
    }

    /** 按主键与编码查询场景：id 与 goods_code 不可混用 */
    @Nested
    @DisplayName("查询奖品定义")
    class QueryTests {

        @Test
        @DisplayName("按主键命中奖品")
        void testGetById() {
            Goods goods = new Goods();
            goods.setId(1L);
            goods.setBusinessCode(BIZ);
            goods.setGoodsCode("points_10");
            when(goodsMapper.selectById(1L)).thenReturn(goods);

            GoodsVO vo = goodsService.getById(1L);

            assertNotNull(vo);
            assertEquals(BIZ, vo.getBusinessCode());
        }

        @Test
        @DisplayName("主键不存在 → 抛异常")
        void testGetByIdNotFound() {
            when(goodsMapper.selectById(1L)).thenReturn(null);
            assertThrows(BizRuntimeException.class, () -> goodsService.getById(1L));
        }

        @Test
        @DisplayName("goodsId 为空 → 拒绝查询")
        void testGetByIdNull() {
            assertThrows(BizRuntimeException.class, () -> goodsService.getById(null));
            verify(goodsMapper, never()).selectById(anyLong());
        }

        @Test
        @DisplayName("getById 按 pw_goods.id 查询，不按 goods_code")
        void testGetByIdUsesPrimaryKey() {
            when(goodsMapper.selectById(1L)).thenReturn(new Goods());
            goodsService.getById(1L);
            verify(goodsMapper).selectById(1L);
            verify(goodsMapper, never()).selectByCode(anyString(), anyString());
        }

        @Test
        @DisplayName("getByCode 按 goods_code 查询，不按主键 id")
        void testGetByCodeUsesCode() {
            Goods goods = new Goods();
            goods.setId(1L);
            goods.setGoodsCode("coupon_5");
            when(goodsMapper.selectByCode(BIZ, "coupon_5")).thenReturn(goods);

            GoodsVO vo = goodsService.getByCode(BIZ, "coupon_5");

            assertNotNull(vo);
            assertEquals("coupon_5", vo.getGoodsCode());
            verify(goodsMapper).selectByCode(BIZ, "coupon_5");
            verify(goodsMapper, never()).selectById(anyLong());
        }
    }

    /** 奖品编码生成场景：缺省编码的前缀规则 */
    @Nested
    @DisplayName("编码生成")
    class CodeTests {

        @Test
        @DisplayName("不传 goodsCode 时后端生成 G 前缀道具编码")
        void testGenerateGoodsCode() {
            GoodsBO bo = goodsBO();
            bo.setGoodsCode(null);
            when(goodsMapper.insert(any(Goods.class))).thenReturn(1);

            GoodsVO created = goodsService.createGoods(bo);

            assertNotNull(created.getGoodsCode());
            assertTrue(created.getGoodsCode().startsWith("G"));
            ArgumentCaptor<Goods> captor = ArgumentCaptor.forClass(Goods.class);
            verify(goodsMapper).insert(captor.capture());
            assertEquals(created.getGoodsCode(), captor.getValue().getGoodsCode());
        }

        @Test
        @DisplayName("奖品类型为空 → 拒绝")
        void testMissingGoodsType() {
            GoodsBO bo = goodsBO();
            bo.setGoodsType(null);
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
            verify(goodsMapper, never()).insert(any(Goods.class));
        }

        @Test
        @DisplayName("非正数发放数量 → 拒绝")
        void testNegativeGoodsValue() {
            GoodsBO bo = goodsBO();
            bo.setGoodsValue(-1L);
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
            bo.setGoodsValue(0L);
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
            verify(goodsMapper, never()).insert(any(Goods.class));
        }

        @Test
        @DisplayName("未指定发放数量 → 默认 1")
        void testDefaultGoodsValue() {
            when(goodsMapper.insert(any(Goods.class))).thenReturn(1);
            GoodsBO bo = goodsBO();
            bo.setGoodsValue(null);

            GoodsVO created = goodsService.createGoods(bo);

            assertEquals(1L, created.getGoodsValue());
        }

        @Test
        @DisplayName("非法状态值 → 拒绝")
        void testInvalidStatus() {
            GoodsBO bo = goodsBO();
            bo.setStatus(2);
            assertThrows(BizRuntimeException.class, () -> goodsService.createGoods(bo));
            verify(goodsMapper, never()).insert(any(Goods.class));
        }

        @Test
        @DisplayName("编码撞唯一键 → 自动重试生成新编码")
        void testRetryOnDuplicateCode() {
            when(goodsMapper.insert(any(Goods.class)))
                    .thenThrow(new DuplicateKeyException("duplicate"))
                    .thenReturn(1);

            GoodsVO created = goodsService.createGoods(goodsBO());

            assertNotNull(created);
            verify(goodsMapper, times(2)).insert(any(Goods.class));
        }
    }

    /** 全量更新与状态切换场景：可空字段可置空，且只写允许的列 */
    @Nested
    @DisplayName("更新与状态切换")
    class UpdateTests {

        @Test
        @DisplayName("updateGoods 可空字段传 null 时显式置空")
        void testUpdateGoodsClearsNullableFields() {
            GoodsBO bo = goodsBO();
            bo.setId(7L);
            bo.setIcon(null);
            bo.setIconUnclaimed(null);
            bo.setIconClaimed(null);
            bo.setIconPending(null);
            bo.setDescription(null);
            when(goodsMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
            when(goodsMapper.selectById(7L)).thenReturn(new Goods());

            goodsService.updateGoods(bo);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<LambdaUpdateWrapper<Goods>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
            verify(goodsMapper).update(isNull(), captor.capture());
            String sqlSet = captor.getValue().getSqlSet();
            assertTrue(sqlSet.contains("icon="), sqlSet);
            assertTrue(sqlSet.contains("icon_unclaimed="), sqlSet);
            assertTrue(sqlSet.contains("icon_claimed="), sqlSet);
            assertTrue(sqlSet.contains("icon_pending="), sqlSet);
            assertTrue(sqlSet.contains("description="), sqlSet);
            assertTrue(captor.getValue().getParamNameValuePairs().containsValue(null),
                    "可空字段未以 null 写入 SET");
            verify(goodsMapper).selectById(7L);
        }

        @Test
        @DisplayName("updateGoods 不改 goodsCode 且使用条件更新")
        void testUpdateGoodsKeepsCode() {
            GoodsBO bo = goodsBO();
            bo.setId(7L);
            bo.setGoodsCode("hacked_code");
            when(goodsMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
            when(goodsMapper.selectById(7L)).thenReturn(new Goods());

            goodsService.updateGoods(bo);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<LambdaUpdateWrapper<Goods>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
            verify(goodsMapper).update(isNull(), captor.capture());
            String sqlSegment = captor.getValue().getSqlSet() + " " + captor.getValue().getSqlSegment();
            assertFalse(sqlSegment.contains("goods_code"));
            assertFalse(sqlSegment.contains("create_time"));
            assertTrue(sqlSegment.contains("business_code"));
            verify(goodsMapper, never()).updateById(any(Goods.class));
        }

        @Test
        @DisplayName("updateStatus 仅按 id 更新 status 与 update_time")
        void testUpdateStatusOnlyStatus() {
            when(goodsMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);

            assertEquals(1, goodsService.updateStatus(7L, 0));

            @SuppressWarnings("unchecked")
            ArgumentCaptor<LambdaUpdateWrapper<Goods>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
            verify(goodsMapper).update(isNull(), captor.capture());
            String sqlSegment = captor.getValue().getSqlSet() + " " + captor.getValue().getSqlSegment();
            assertTrue(sqlSegment.contains("status"));
            assertTrue(sqlSegment.contains("update_time"));
            assertFalse(sqlSegment.contains("goods_name"));
            assertFalse(sqlSegment.contains("business_code"));
            verify(goodsMapper, never()).selectById(any());
            verify(goodsMapper, never()).updateById(any(Goods.class));
        }

        @Test
        @DisplayName("updateStatus 拒绝非法状态")
        void testUpdateStatusInvalid() {
            assertThrows(BizRuntimeException.class, () -> goodsService.updateStatus(7L, 9));
            verify(goodsMapper, never()).update(any(), any());
        }

        @Test
        @DisplayName("updateStatus 缺少主键时拒绝更新")
        void testUpdateStatusRequiresId() {
            assertThrows(BizRuntimeException.class, () -> goodsService.updateStatus(null, 0));
            verify(goodsMapper, never()).update(any(), any());
        }
    }

    @Nested
    @DisplayName("后台全量查询与业务隔离删除")
    class AdminTests {

        @Test
        @DisplayName("listAllByBusinessCode 返回含禁用在内的全部道具")
        void testListAllByBusinessCode() {
            when(goodsMapper.selectAllByBusinessCode(BIZ)).thenReturn(List.of(new Goods()));

            assertEquals(1, goodsService.listAllByBusinessCode(BIZ).size());
            verify(goodsMapper).selectAllByBusinessCode(BIZ);
        }

        @Test
        @DisplayName("listAllByBusinessCode 空业务编码 → 拒绝")
        void testListAllBlankBusinessCode() {
            assertThrows(BizRuntimeException.class, () -> goodsService.listAllByBusinessCode(""));
            verify(goodsMapper, never()).selectAllByBusinessCode(any());
        }

        @Test
        @DisplayName("deleteByBusinessCodeAndId 按业务编码与主键删除")
        void testDeleteByBusinessCodeAndId() {
            when(goodsMapper.deleteByBusinessCodeAndId(BIZ, 7L)).thenReturn(1);

            goodsService.deleteByBusinessCodeAndId(BIZ, 7L);

            verify(goodsMapper).deleteByBusinessCodeAndId(BIZ, 7L);
        }

        @Test
        @DisplayName("deleteByBusinessCodeAndId 未命中 → 抛数据不存在")
        void testDeleteNotFound() {
            when(goodsMapper.deleteByBusinessCodeAndId(BIZ, 7L)).thenReturn(0);

            assertThrows(BizRuntimeException.class, () -> goodsService.deleteByBusinessCodeAndId(BIZ, 7L));
        }
    }
}
