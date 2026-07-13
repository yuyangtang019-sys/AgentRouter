package com.volunteer.web.domain.param;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.volunteer.common.core.enums.DeviceStatusEnum;
import com.volunteer.common.core.enums.DeviceTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * openRouter绑定设备传参
 *
 * @author zhongzheng
 * @since 2026-04-13 10:52:08
 */
@Data
public class OpenRouterDeviceInfoParam implements Serializable {


    /**
     *  所属用户ID
     */
    private String userId;

    /**
     *  设备唯一ID（如：AI-IOT-8829-X）
     */
    private String deviceId;

    /**
     *  设备类型（灯光设备、传感器、控制器、执行元件等）
     *  @see DeviceTypeEnum
     */
    private String deviceType;

    /**
     *  所属客户（如：万科物业管理部、龙湖地产事业部）
     */
    private String customer;

    /**
     *  设备状态：1-在线，0-离线，2-故障（可根据业务扩展）
     * @see DeviceStatusEnum
     */
    private Integer status;

    /**
     *  最后心跳时间
     */
    private LocalDateTime lastHeartbeatTime;

}
