package com.a2v.server.service;

import com.a2v.server.entity.MilestoneConfig;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface MilestoneService extends IService<MilestoneConfig> {

    /**
     * 获取全部里程碑配置（按 idx 升序）
     */
    List<MilestoneConfig> getAllConfigs();

    /**
     * 更新单个里程碑的偏移天数
     */
    MilestoneConfig updateOffsetDay(int id, Integer offsetDays);

    /**
     * 触发全量重算，在修改偏移之后调用，重新计算所有订单下一节点状态
     */
    List<MilestoneConfig> recalculate();
}
