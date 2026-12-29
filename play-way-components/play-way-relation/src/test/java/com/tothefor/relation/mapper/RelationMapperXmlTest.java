package com.tothefor.relation.mapper;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 校验关联模块 Mapper XML */
class RelationMapperXmlTest {

    @Test
    @DisplayName("SQL 不含 SELECT *，且 AND 条件必须存在 WHERE")
    void validateXml() {
        for (String resource : new String[]{
                "mapper/RelationActivityMapper.xml",
                "mapper/RelationMapper.xml"
        }) {
            Configuration configuration = new Configuration();
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(resource)) {
                assertTrue(is != null, "缺少 Mapper XML: " + resource);
                new XMLMapperBuilder(is, configuration, resource, configuration.getSqlFragments()).parse();
            } catch (Exception e) {
                throw new AssertionError("解析失败: " + resource, e);
            }
            for (MappedStatement ms : configuration.getMappedStatements()) {
                String sql = ms.getBoundSql(params()).getSql().replaceAll("\\s+", " ").trim();
                assertFalse(sql.matches("(?i).*SELECT\\s+\\*.*"), () -> ms.getId() + " 使用了 SELECT *");
                assertTrue(!sql.contains(" AND ") || sql.contains(" WHERE "),
                        () -> ms.getId() + " 生成的 SQL 缺少 WHERE: " + sql);
                assertFalse(sql.matches("(?i).*FROM\\s+\\S+\\s+AND\\s+.*"),
                        () -> ms.getId() + " 生成的 SQL 在 FROM 后直接出现 AND: " + sql);
            }
            if ("mapper/RelationMapper.xml".equals(resource)) {
                MappedStatement selectByUser = configuration.getMappedStatements().stream()
                        .filter(ms -> ms.getId().endsWith("selectByUser"))
                        .findFirst().orElseThrow();
                Map<String, Object> blankUser = params();
                blankUser.put("userId", null);
                String allSql = selectByUser.getBoundSql(blankUser).getSql().replaceAll("\\s+", " ").trim();
                assertTrue(allSql.contains("WHERE") && !allSql.contains("user_id ="),
                        () -> "userId 为空时应查组件全部关系: " + allSql);
                MappedStatement countByUser = configuration.getMappedStatements().stream()
                        .filter(ms -> ms.getId().endsWith("countByUser"))
                        .findFirst().orElseThrow();
                String countSql = countByUser.getBoundSql(params()).getSql().replaceAll("\\s+", " ").trim();
                assertTrue(countSql.contains("source_count") && countSql.contains("target_count")
                        && countSql.contains("status = 1"),
                        () -> "统计 SQL 应分别计算两个方向的有效关联数: " + countSql);
                MappedStatement existsPair = configuration.getMappedStatements().stream()
                        .filter(ms -> ms.getId().endsWith("existsPair"))
                        .findFirst().orElseThrow();
                String existsSql = existsPair.getBoundSql(params()).getSql().replaceAll("\\s+", " ").trim();
                assertTrue(existsSql.matches("(?i).*SELECT\\s+COUNT\\s*\\(.*"),
                        () -> "existsPair 应返回 COUNT 避免无记录时返回 null 导致 int 拆箱失败: " + existsSql);
            }
        }
    }

    private static Map<String, Object> params() {
        Map<String, Object> params = new HashMap<>();
        params.put("businessCode", "tothefor");
        params.put("relationCode", "C00000001");
        params.put("userId", "u1");
        params.put("targetUserId", "u2");
        params.put("activityId", 1L);
        params.put("activityName", "好友");
        params.put("description", "# 活动介绍");
        params.put("startTime", null);
        params.put("endTime", null);
        params.put("status", 1);
        params.put("keyword", "");
        params.put("now", java.time.LocalDateTime.now());
        return params;
    }
}
