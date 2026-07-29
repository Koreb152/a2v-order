package com.a2v.server.service.impl;

import com.a2v.common.vo.ChecklistItemVO;
import com.a2v.server.entity.ChecklistItem;
import com.a2v.server.entity.ChecklistTemplate;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.ChecklistItemMapper;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.ChecklistItemService;
import com.a2v.server.service.ChecklistTemplateService;
import com.a2v.server.websocket.WebSocketPushService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ChecklistItemServiceImpl extends ServiceImpl<ChecklistItemMapper, ChecklistItem>
    implements ChecklistItemService {

    private final ChecklistItemMapper checklistItemMapper;
    private final ChecklistTemplateService checklistTemplateService;
    private final OrderInfoMapper orderInfoMapper;
    private final WebSocketPushService webSocketPushService;

    public ChecklistItemServiceImpl(ChecklistItemMapper checklistItemMapper,
                                    ChecklistTemplateService checklistTemplateService,
                                    OrderInfoMapper orderInfoMapper,
                                    WebSocketPushService webSocketPushService) {
        this.checklistItemMapper = checklistItemMapper;
        this.checklistTemplateService = checklistTemplateService;
        this.orderInfoMapper = orderInfoMapper;
        this.webSocketPushService = webSocketPushService;
    }

    /**
     * 根据清单模板为订单批量创建 29 条明细，初始状态为 NOT_STARTED
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchCreateItems(String orderId) {
        OrderInfo order = orderInfoMapper.selectById(orderId);
        List<ChecklistTemplate> templates = checklistTemplateService.getAllTemplates();
        for (ChecklistTemplate tpl : templates) {
            ChecklistItem item = new ChecklistItem();
            item.setOrderId(orderId);
            item.setItemNo(tpl.getItemNo());
            item.setStatus("NOT_STARTED");
            if (order != null && order.getOrderDate() != null && tpl.getOffsetDays() != null) {
                item.setPlanDate(order.getOrderDate().plusDays(tpl.getOffsetDays()));
            }
            checklistItemMapper.insert(item);
        }
        log.info("为订单创建 {} 条跟单明细: orderId={}", templates.size(), orderId);
    }

    /**
     * 按订单 ID 查询所有明细（按 itemNo 升序）
     */
    @Override
    public List<ChecklistItem> getItemsByOrderId(String orderId) {
        return list(new LambdaQueryWrapper<ChecklistItem>()
            .eq(ChecklistItem::getOrderId, orderId)
            .orderByAsc(ChecklistItem::getItemNo));
    }

    /**
     * 更新单条明细，仅更新非空字段
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateItem(Long id, String status, LocalDate actualDate, String remark) {
        ChecklistItem item = checklistItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException("明细项不存在");
        }
        if (status != null) {
            item.setStatus(status);
        }
        if (actualDate != null) {
            item.setActualDate(actualDate);
        }
        if (remark != null) {
            item.setRemark(remark);
        }
        // 如果更新成功，推送更新消息
        boolean updated = checklistItemMapper.updateById(item) > 0;
        if (updated) {
            webSocketPushService.pushChecklistUpdated(item.getOrderId(), item.getItemNo());
        }
        return updated;
    }

    /**
     * 通过 orderId + itemNo 定位并更新明细。
     * 若状态改为 COMPLETED 且模板该项有关键里程碑，自动推进订单 currentMilestone（BR-4）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateItemByItemNo(String orderId, int itemNo, String status,
                                      LocalDate actualDate, String remark) {
        ChecklistItem item = getOne(new LambdaQueryWrapper<ChecklistItem>()
            .eq(ChecklistItem::getOrderId, orderId)
            .eq(ChecklistItem::getItemNo, itemNo));
        if (item == null) {
            log.warn("更新明细失败, 明细不存在: orderId={}, itemNo={}", orderId, itemNo);
            throw new BusinessException("明细项不存在");
        }
        if (status != null) {
            item.setStatus(status);
        }
        if (actualDate != null) {
            item.setActualDate(actualDate);
        }
        if (remark != null) {
            item.setRemark(remark);
        }
        boolean updated = checklistItemMapper.updateById(item) > 0;
        log.info("更新清单明细: orderId={}, itemNo={}, status={}", orderId, itemNo, status);

        // BR-4: 若状态为 COMPLETED 且模板项有关键里程碑，推进订单 cm
        if (updated && "COMPLETED".equals(status)) {
            List<ChecklistTemplate> templates = checklistTemplateService.getAllTemplates();
            Integer keyMilestone = templates.stream()
                .filter(t -> t.getItemNo() == itemNo)
                .findFirst()
                .map(ChecklistTemplate::getKeyMilestone)
                .orElse(null);
            if (keyMilestone != null) {
                OrderInfo order = orderInfoMapper.selectById(orderId);
                if (order != null) {
                    int currentCm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
                    if (keyMilestone > currentCm) {
                        order.setCurrentMilestone(keyMilestone);
                        orderInfoMapper.updateById(order);
                        webSocketPushService.pushOrderUpdated(orderId);
                        log.info("BR-4 推进里程碑: orderId={}, itemNo={}, cm={}->{}",
                            orderId, itemNo, currentCm, keyMilestone);
                    }
                }
            }
        }

        if (updated) {
            webSocketPushService.pushChecklistUpdated(orderId, itemNo);
        }
        return updated;
    }

    /**
     * 按订单 ID 查询明细（简易，不合并模板）
     */
    @Override
    public List<ChecklistItem> listByOrderId(String orderId) {
        return getItemsByOrderId(orderId);
    }

    /**
     * 查询订单明细并合并模板字段
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ChecklistItemVO> getItemsWithTemplate(String orderId) {
        List<ChecklistItem> items = getItemsByOrderId(orderId);
        // 如果明细为空，自动补建（兜底：防止因模板表为空或导入时未创建明细导致空白）
        if (items.isEmpty()) {
            log.warn("订单明细为空，尝试自动补建: orderId={}", orderId);
            batchCreateItems(orderId);
            items = getItemsByOrderId(orderId);
        }
        List<ChecklistTemplate> templates = checklistTemplateService.getAllTemplates();
        Map<Integer, ChecklistTemplate> tplMap = templates.stream()
            .collect(Collectors.toMap(ChecklistTemplate::getItemNo, t -> t));

        List<ChecklistItemVO> voList = new ArrayList<>();
        for (ChecklistItem item : items) {
            ChecklistItemVO vo = new ChecklistItemVO();
            BeanUtils.copyProperties(item, vo);
            ChecklistTemplate tpl = tplMap.get(item.getItemNo());
            if (tpl != null) {
                BeanUtils.copyProperties(tpl, vo);
            }
            voList.add(vo);
        }
        return voList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void regeneratePlanDates(String orderId) {
        OrderInfo order = orderInfoMapper.selectById(orderId);
        if (order == null || order.getOrderDate() == null) {
            return;
        }
        List<ChecklistTemplate> templates = checklistTemplateService.getAllTemplates();
        List<ChecklistItem> items = getItemsByOrderId(orderId);
        Map<Integer, ChecklistTemplate> tplMap = templates.stream()
            .collect(Collectors.toMap(ChecklistTemplate::getItemNo, t -> t));

        for (ChecklistItem item : items) {
            ChecklistTemplate tpl = tplMap.get(item.getItemNo());
            if (tpl != null && tpl.getOffsetDays() != null) {
                item.setPlanDate(order.getOrderDate().plusDays(tpl.getOffsetDays()));
            } else {
                item.setPlanDate(null);
            }
            updateById(item);
        }
        log.info("重算 plan_date 完成: orderId={}, count={}", orderId, items.size());
    }
}
