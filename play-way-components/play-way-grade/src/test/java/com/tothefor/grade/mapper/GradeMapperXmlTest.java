package com.tothefor.grade.mapper;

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

/** 校验 Mapper XML 动态 SQL */
class GradeMapperXmlTest {

    @Test
    @DisplayName("所有包含 AND 条件的 SQL 必须存在 WHERE 子句")
    void codeConditionMustHaveWhere() {
        for (String resource : new String[]{
                "mapper/GradeActivityMapper.xml",
                "mapper/GradeLevelMapper.xml",
                "mapper/GradeUserMapper.xml"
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
                assertTrue(sql.contains(" AND ") ? sql.contains(" WHERE ") : true,
                        () -> ms.getId() + " 生成的 SQL 缺少 WHERE: " + sql);
                assertFalse(sql.matches("(?i).*FROM\\s+\\S+\\s+AND\\s+.*"),
                        () -> ms.getId() + " 生成的 SQL 在 FROM 后直接出现 AND: " + sql);
            }
        }
    }

    private static Map<String, Object> params() {
        Map<String, Object> params = new HashMap<>();
        params.put("businessCode", "tothefor");
        params.put("gradeCode", "G1");
        params.put("userId", "u1");
        params.put("userIds", java.util.List.of("u1", "u2"));
        params.put("activityId", 1L);
        params.put("levelId", 1);
        params.put("levelIdPk", 1L);
        params.put("levelCode", "L1");
        params.put("levelName", "青铜");
        params.put("requiredScore", 100L);
        params.put("awardPoolCode", "A1");
        params.put("activityName", "活动");
        params.put("description", "# 活动介绍");
        params.put("startTime", null);
        params.put("endTime", null);
        params.put("status", 1);
        params.put("keyword", "");
        params.put("id", 1L);
        params.put("delta", 1L);
        params.put("now", java.time.LocalDateTime.now());
        return params;
    }
}
