package com.tothefor.core.service;

import java.util.Collection;
import java.util.Map;

/** 用户昵称查询提供者，由用户所属模块实现，避免通用组件依赖具体业务表 */
public interface UserNicknameProvider {

    /** 按用户业务 ID 批量查询昵称，返回 userId -> nickname */
    Map<String, String> findNicknames(Collection<String> userIds);
}
