package com.tothefor.award.mapper;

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
class AwardMapperXmlTest {

    @Test
    @DisplayName("所有包含 AND 条件的 SQL 必须存在 WHERE 子句")
    void codeConditionMustHaveWhere() {
        for (String resource : new String[]{
                "mapper/AwardPoolMapper.xml",
                "mapper/AwardRuleMapper.xml",
                "mapper/AwardRecordMapper.xml"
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
                if (ms.getId().endsWith("AwardRecordMapper.updateSendStatus")) {
                    assertTrue(sql.contains("send_status = ?"),
                            () -> "发奖状态更新必须带原状态 CAS 条件: " + sql);
                }
            }
        }
    }

    private static Map<String, Object> params() {
        Map<String, Object> params = new HashMap<>();
        params.put("businessCode", "tothefor");
        params.put("poolCode", "P1");
        params.put("ruleCode", "R1");
        params.put("goodsCode", "G1");
        params.put("sourceCode", "AWARD");
        params.put("userId", "u1");
        params.put("poolId", 1L);
        params.put("ruleId", 1L);
        params.put("recordId", 1L);
        params.put("poolName", "奖池");
        params.put("startTime", null);
        params.put("endTime", null);
        params.put("status", 1);
        params.put("keyword", "");
        params.put("limit", 10);
        params.put("scope", "USER");
        params.put("count", 1);
        params.put("probability", "50.00");
        params.put("stock", 100);
        params.put("remainStock", 100);
        params.put("sendQuantity", 1);
        params.put("limitScope", null);
        params.put("limitPeriod", null);
        params.put("limitCount", null);
        params.put("guaranteeScope", null);
        params.put("guaranteeCount", null);
        params.put("needReceive", 0);
        params.put("expectedStatus", 0);
        params.put("sendStatus", 0);
        params.put("sendTime", java.time.LocalDateTime.now());
        params.put("now", java.time.LocalDateTime.now());
        Map<String, Object> query = new HashMap<>();
        query.put("businessCode", "tothefor");
        params.put("query", query);
        return params;
    }
}
