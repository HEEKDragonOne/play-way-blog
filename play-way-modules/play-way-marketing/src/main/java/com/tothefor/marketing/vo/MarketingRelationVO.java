package com.tothefor.marketing.vo;

import com.tothefor.relation.vo.RelationVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 后台关联关系出参，补充双方用户昵称便于核对 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RelationVO.class)
public class MarketingRelationVO extends RelationVO {

    private String userNickname;

    private String targetUserNickname;
}
