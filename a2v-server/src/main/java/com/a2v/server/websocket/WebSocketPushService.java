package com.a2v.server.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class WebSocketPushService {

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketPushService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * 订单列表变更 → 刷新 Dashboard
     */
    public void pushOrderListChanged() {
        try {
            messagingTemplate.convertAndSend("/topic/orders",
                Map.of("type", "ORDER_LIST_CHANGED"));
        } catch (Exception e) {
            log.warn("WebSocket 推送订单列表变更失败", e);
        }
    }

    /**
     * 某个订单信息变更 → 刷新订单详情
     */
    public void pushOrderUpdated(String orderId) {
        try {
            messagingTemplate.convertAndSend("/topic/orders/" + orderId,
                Map.of("type", "ORDER_UPDATED", "orderId", orderId));
        } catch (Exception e) {
            log.warn("WebSocket 推送订单更新失败: orderId={}", orderId, e);
        }
    }

    /**
     * 跟单明细变更 → 刷新跟单明细列表
     */
    public void pushChecklistUpdated(String orderId, int itemNo) {
        try {
            messagingTemplate.convertAndSend("/topic/orders/" + orderId + "/checklist",
                Map.of("type", "CHECKLIST_UPDATED", "orderId", orderId, "itemNo", itemNo));
        } catch (Exception e) {
            log.warn("WebSocket 推送跟单明细更新失败: orderId={}, itemNo={}", orderId, itemNo, e);
        }
    }

    /**
     * 导入完成 → 提示导入结果
     */
    public void pushImportCompleted(int count) {
        try {
            messagingTemplate.convertAndSend("/topic/import",
                Map.of("type", "IMPORT_COMPLETED", "count", count));
        } catch (Exception e) {
            log.warn("WebSocket 推送导入完成失败", e);
        }
    }
}
