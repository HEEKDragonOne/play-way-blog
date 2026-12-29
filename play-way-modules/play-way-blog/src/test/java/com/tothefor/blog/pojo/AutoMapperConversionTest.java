package com.tothefor.blog.pojo;

import com.tothefor.blog.pojo.bo.CategorySaveBO;
import com.tothefor.blog.pojo.entity.BlogCategory;
import com.tothefor.blog.pojo.entity.BlogComment;
import com.tothefor.blog.pojo.entity.BlogFileCabinet;
import com.tothefor.blog.pojo.entity.BlogUser;
import com.tothefor.blog.pojo.vo.CabinetVO;
import com.tothefor.blog.pojo.vo.CategoryVO;
import com.tothefor.blog.pojo.vo.CommentVO;
import com.tothefor.blog.pojo.vo.PortalUserProfileVO;
import com.tothefor.core.util.MapstructUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** @AutoMapper 生成的转换器验证 */
@DisplayName("实体与 BO/VO 自动转换测试")
class AutoMapperConversionTest {

    @Test
    @DisplayName("实体转 VO 保留同名字段")
    void testEntityToVo() {
        BlogComment comment = new BlogComment();
        comment.setId(1L);
        comment.setArticleId(2L);
        comment.setNickname("访客");
        comment.setContent("测试评论");

        CommentVO vo = MapstructUtils.convert(comment, CommentVO.class);
        assertEquals(1L, vo.getId());
        assertEquals(2L, vo.getArticleId());
        assertEquals("访客", vo.getNickname());
        assertEquals("测试评论", vo.getContent());
        assertNull(MapstructUtils.convert(null, CommentVO.class));
    }

    @Test
    @DisplayName("BO 转实体保留同名字段，实体多余字段保持默认")
    void testBoToEntity() {
        CategorySaveBO bo = new CategorySaveBO();
        bo.setName("前端");
        bo.setParentId(0L);
        bo.setSort(3);

        BlogCategory entity = MapstructUtils.convert(bo, BlogCategory.class);
        assertEquals("前端", entity.getName());
        assertEquals(0L, entity.getParentId());
        assertEquals(3, entity.getSort());
        assertNull(entity.getId());
    }

    @Test
    @DisplayName("文件柜实体转 VO 保留基础字段，派生字段留空由业务计算")
    void testCabinetToVo() {
        BlogFileCabinet entity = new BlogFileCabinet();
        entity.setId(5L);
        entity.setCode("ABC123");
        entity.setTitle("示例");
        entity.setContentType("TEXT");
        entity.setFileSize(12L);
        entity.setExpireTime(LocalDateTime.of(2026, 12, 24, 10, 0));

        CabinetVO vo = MapstructUtils.convert(entity, CabinetVO.class);
        assertEquals(5L, vo.getId());
        assertEquals("ABC123", vo.getCode());
        assertEquals("示例", vo.getTitle());
        assertEquals("TEXT", vo.getContentType());
        assertEquals(12L, vo.getFileSize());
        assertEquals(entity.getExpireTime(), vo.getExpireTime());
        assertNull(vo.getExpired());
        assertNull(vo.getExhausted());
    }

    @Test
    @DisplayName("用户实体转公开资料 VO，业务ID转字符串")
    void testUserToProfileVo() {
        BlogUser user = new BlogUser();
        user.setLtUuid(123456789L);
        user.setNickname("墨客");
        user.setAvatar("avatar/demo.png");

        PortalUserProfileVO vo = MapstructUtils.convert(user, PortalUserProfileVO.class);
        assertEquals("123456789", vo.getLtUuid());
        assertEquals("墨客", vo.getNickname());
        assertEquals("avatar/demo.png", vo.getAvatar());
    }
}
