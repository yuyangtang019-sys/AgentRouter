package com.volunteer.common.core.enums;

import lombok.Getter;

import java.util.Objects;

/**
 * 会员订单支付状态枚举
 */
public enum MemberOrderStatusEnum {

    /**
     * 待支付
     */
    PENDING(0, "USERPAYING", "待支付"),

    /**
     * 支付成功
     */
    SUCCESS(1, "SUCCESS", "支付成功"),

    /**
     * 已关闭
     */
    CLOSED(2, "CLOSED", "已关闭"),

    /**
     * 未支付（订单未完成支付）
     */
    NOT_PAY(3, "NOTPAY", "未支付"),

    /**
     * 已退款
     */
    REFUND(4, "REFUND", "已退款"),

    /**
     * 已撤销
     */
    REVOKED(5, "REVOKED", "已撤销"),

    /**
     * 支付失败
     */
    PAY_ERROR(6, "PAYERROR", "支付失败"),

    /**
     * 已接收（等待处理）
     */
    ACCEPT(7, "ACCEPT", "已接收");

    @Getter
    private final Integer code;

    @Getter
    private final String tradeState;

    @Getter
    private final String description;

    MemberOrderStatusEnum(Integer code, String tradeState, String description) {
        this.code = code;
        this.tradeState = tradeState;
        this.description = description;
    }

    /**
     * 根据微信支付状态值获取对应的枚举对象
     *
     * @param tradeState 微信支付状态值
     * @return 对应的枚举对象
     * @throws IllegalArgumentException 如果传入的状态值无效
     */
    public static MemberOrderStatusEnum fromTradeState(String tradeState) {
        for (MemberOrderStatusEnum status : values()) {
            if (status.getTradeState().equals(tradeState)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的微信支付状态值: " + tradeState);
    }

    /**
     * 根据code获取对应的枚举值
     *
     * @param code 支付状态码
     * @return 对应的枚举值
     */
    public static MemberOrderStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MemberOrderStatusEnum status : values()) {
            if (Objects.equals(status.getCode(), code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的支付状态码: " + code);
    }

    /**
     * 判断某个code是否存在
     *
     * @param code 要判断的状态码
     * @return 如果存在返回 true，否则返回 false
     */
    public static boolean existsByCode(Integer code) {
        if (code == null) {
            return false;
        }
        for (MemberOrderStatusEnum status : values()) {
            if (Objects.equals(status.getCode(), code)) {
                return true;
            }
        }
        return false;
    }
}