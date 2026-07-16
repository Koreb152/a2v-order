package com.a2v.server.service;

import com.a2v.common.dto.OrderInfoDTO;
import com.a2v.common.vo.OrderListVO;
import com.a2v.common.vo.OrderPageVO;
import com.a2v.server.entity.OrderInfo;
import com.baomidou.mybatisplus.extension.service.IService;

public interface OrderInfoService extends IService<OrderInfo> {

    Boolean addOrder(OrderInfoDTO dto);

    Boolean updateOrder(String id, OrderInfoDTO dto);

    Boolean deleteOrder(String id);

    OrderInfo getOrderById(String id);

    OrderListVO getOrderDetail(String id);

    OrderPageVO pageOrder(int page, int pageSize, String status, String keyword,
                          String category, String region, String rep, String sortBy);
}
