package io.github.cregiskit.openplatform.dto.request;

import lombok.Builder;
import lombok.Data;

/**
 * Get unit address request (按账户查询可用地址，含链上余额).
 * Maps to OpenAPI `ThirdAddressRequest`.
 *
 * <p>破坏性变更（v1）：{@code coinId} / {@code network} 已由账户（cusAccountId）决定，
 * 不再是有效入参——保留字段仅为兼容旧调用方，值会被后端忽略。新增 {@code balanceGt}
 * 余额阈值（链上最小单位，十进制字符串），传入即走「余额过滤」路径（严格大于、按余额降序）。
 */
@Data
@Builder
public class GetUnitAddressRequest {
    /** 财务单元ID（必填） */
    private Long unitId;
    /** 每页数量（默认 10） */
    private Integer pageSize;
    /** 页码（默认 1） */
    private Integer pageNum;
    /**
     * 余额阈值（链上最小单位，十进制字符串）。
     * 传入即按余额过滤（balance &gt; balanceGt，按余额降序）；不传则按创建时间倒序、并回填本页余额。
     */
    private String balanceGt;
    /** 账户类型（已不参与逻辑，保留字段） */
    private String accountType;
    /**
     * @deprecated 已移除，币种由 {@code cusAccountId} 对应账户决定，传入会被后端忽略。
     */
    @Deprecated
    private String coinId;
    /**
     * @deprecated 已移除，网络由 {@code cusAccountId} 对应账户决定，传入会被后端忽略。
     */
    @Deprecated
    private String network;
}
