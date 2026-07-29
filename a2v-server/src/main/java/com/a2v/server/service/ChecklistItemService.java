package com.a2v.server.service;

import com.a2v.common.vo.ChecklistItemVO;
import com.a2v.server.entity.ChecklistItem;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDate;
import java.util.List;

public interface ChecklistItemService extends IService<ChecklistItem> {

    /**
     * 根据模板为订单批量创建 29 条跟单明细
     */
    void batchCreateItems(String orderId);

    /**
     * 按订单 ID 查询所有明细（按 itemNo 升序）
     */
    List<ChecklistItem> getItemsByOrderId(String orderId);

    /**
     * 更新单条明细的状态、实际日期和备注
     */
    Boolean updateItem(Long id, String status, LocalDate actualDate, String remark);

    /**
     * 通过订单 ID + 明细序号更新单条明细（含 BR-4 里程碑联动）
     */
    Boolean updateItemByItemNo(String orderId, int itemNo, String status, LocalDate actualDate, String remark);

    /**
     * 按订单 ID 查询明细，合并模板字段
     */
    List<ChecklistItemVO> getItemsWithTemplate(String orderId);

    /**
     * 按订单 ID 查询明细列表
     */
    List<ChecklistItem> listByOrderId(String orderId);

    /**
     * 根据模板为订单重新生成 plan_date
     */
    void regeneratePlanDates(String orderId);
}
