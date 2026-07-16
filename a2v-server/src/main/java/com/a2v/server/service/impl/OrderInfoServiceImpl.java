package com.a2v.server.service.impl;

import com.a2v.common.dto.OrderInfoDTO;
import com.a2v.common.vo.OrderListVO;
import com.a2v.common.vo.OrderPageVO;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.ChecklistItemService;
import com.a2v.server.service.CpaCalculator;
import com.a2v.server.service.OrderInfoService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;

@Slf4j
@Service
public class OrderInfoServiceImpl extends ServiceImpl<OrderInfoMapper, OrderInfo> implements OrderInfoService {

    @Autowired
    private OrderInfoMapper orderInfoMapper;

    @Autowired
    private ChecklistItemService checklistItemService;

    @Autowired
    private CpaCalculator cpaCalculator;

    /**
     * 新建订单：写入 order_info → 自动生成 29 条跟单明细（status=NOT_STARTED）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean addOrder(OrderInfoDTO dto) {
        OrderInfo order = new OrderInfo();
        order.setId(UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        order.setContract(dto.getContract());
        order.setPo(dto.getPo());
        order.setCategory(dto.getCategory());
        order.setRegion(dto.getRegion());
        order.setProduct(dto.getProduct());
        order.setQty(dto.getQty());
        order.setFactory(dto.getFactory());
        order.setRep(dto.getRep());
        order.setPm(dto.getPm());
        order.setCpaVer(dto.getCpaVer());
        order.setOrderDate(dto.getOrderDate());
        order.setCurrentMilestone(dto.getCurrentMilestone() != null ? dto.getCurrentMilestone() : 0);
        order.setShipDate(dto.getShipDate());
        order.setContainerNo(dto.getContainerNo());
        order.setForwarder(dto.getForwarder());
        order.setRemark(dto.getRemark());
        order.setCreatedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        //订单插入成功
        boolean ok = orderInfoMapper.insert(order) > 0;
        //插入对应跟单明细
        if (ok) {
            checklistItemService.batchCreateItems(order.getId());
            log.info("订单创建成功: id={}, contract={}", order.getId(), order.getContract());
        }
        return ok;
    }

    /**
     * 更新订单：非空字段局部更新，不修改已生成的跟单明细
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateOrder(String id, OrderInfoDTO dto) {
        OrderInfo order = orderInfoMapper.selectById(id);
        if (order == null) {
            log.warn("更新订单失败, 订单不存在: id={}", id);
            throw new BusinessException("订单不存在");
        }
        if (dto.getContract() != null) {
            order.setContract(dto.getContract());
        }
        if (dto.getPo() != null) {
            order.setPo(dto.getPo());
        }
        if (dto.getCategory() != null) {
            order.setCategory(dto.getCategory());
        }
        if (dto.getRegion() != null) {
            order.setRegion(dto.getRegion());
        }
        if (dto.getProduct() != null) {
            order.setProduct(dto.getProduct());
        }
        if (dto.getQty() != null) {
            order.setQty(dto.getQty());
        }
        if (dto.getFactory() != null) {
            order.setFactory(dto.getFactory());
        }
        if (dto.getRep() != null) {
            order.setRep(dto.getRep());
        }
        if (dto.getPm() != null) {
            order.setPm(dto.getPm());
        }
        if (dto.getCpaVer() != null) {
            order.setCpaVer(dto.getCpaVer());
        }
        if (dto.getOrderDate() != null) {
            order.setOrderDate(dto.getOrderDate());
        }
        if (dto.getCurrentMilestone() != null) {
            order.setCurrentMilestone(dto.getCurrentMilestone());
        }
        if (dto.getShipDate() != null) {
            order.setShipDate(dto.getShipDate());
        }
        if (dto.getContainerNo() != null) {
            order.setContainerNo(dto.getContainerNo());
        }
        if (dto.getForwarder() != null) {
            order.setForwarder(dto.getForwarder());
        }
        if (dto.getRemark() != null) {
            order.setRemark(dto.getRemark());
        }
        order.setUpdatedBy(SecurityContextHolder.getContext().getAuthentication().getName());
        boolean ok = orderInfoMapper.updateById(order) > 0;
        if (ok) {
            log.info("订单更新成功: id={}", id);
        }
        return ok;
    }

    /**
     * 删除订单：按主键物理删除
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteOrder(String id) {
        OrderInfo order = orderInfoMapper.selectById(id);
        if (order == null) {
            log.warn("删除订单失败, 订单不存在: id={}", id);
            throw new BusinessException("订单不存在");
        }
        boolean ok = orderInfoMapper.deleteById(id) > 0;
        if (ok) {
            log.info("订单删除成功: id={}", id);
        }
        return ok;
    }

    /**
     * 按 ID 获取订单实体（原始数据，无 CPA 派生字段）
     */
    @Override
    public OrderInfo getOrderById(String id) {
        return orderInfoMapper.selectById(id);
    }

    /**
     * 获取订单详情（含 CPA 派生字段：下一节点、状态、进度等）
     */
    @Override
    public OrderListVO getOrderDetail(String id) {
        OrderInfo order = orderInfoMapper.selectById(id);
        if (order == null) {
            return null;
        }
        return buildOrderListVO(order);
    }

    /**
     * 分页查询台账列表：关键词模糊搜索 + 多条件精确筛选 + 排序
     * 每行记录附带 CPA 派生字段及状态统计
     */
    @Override
    public OrderPageVO pageOrder(int page, int pageSize, String status, String keyword,
                                 String category, String region, String rep, String sortBy) {
        log.info("分页查询订单: page={}, size={}, keyword={}, status={}", page, pageSize, keyword, status);
        LambdaQueryWrapper<OrderInfo> wrapper = new LambdaQueryWrapper<>();

        // 关键词模糊搜索
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                .like(OrderInfo::getContract, keyword)
                .or().like(OrderInfo::getPo, keyword)
                .or().like(OrderInfo::getFactory, keyword)
                .or().like(OrderInfo::getRep, keyword)
                .or().like(OrderInfo::getProduct, keyword));
        }
        // 精确筛选
        if (StringUtils.hasText(category)) {
            wrapper.eq(OrderInfo::getCategory, category);
        }
        if (StringUtils.hasText(region)) {
            wrapper.eq(OrderInfo::getRegion, region);
        }
        if (StringUtils.hasText(rep)) {
            wrapper.eq(OrderInfo::getRep, rep);
        }
        // 排序
        if (StringUtils.hasText(sortBy)) {
            switch (sortBy) {
                case "shipDate":
                    wrapper.orderByDesc(OrderInfo::getShipDate);
                    break;
                case "qty":
                    wrapper.orderByDesc(OrderInfo::getQty);
                    break;
                case "updatedAt":
                    wrapper.orderByDesc(OrderInfo::getUpdatedAt);
                    break;
                default:
                    wrapper.orderByDesc(OrderInfo::getUpdatedAt);
            }
        } else {
            wrapper.orderByDesc(OrderInfo::getUpdatedAt);
        }

        Page<OrderInfo> pageObj = new Page<>(page, pageSize);
        Page<OrderInfo> result = orderInfoMapper.selectPage(pageObj, wrapper);

        Map<String, Long> statsMap = new HashMap<>();
        statsMap.put("total", 0L);
        statsMap.put("running", 0L);
        statsMap.put("urgent", 0L);
        statsMap.put("delayed", 0L);
        statsMap.put("completed", 0L);
        statsMap.put("notStarted", 0L);

        List<OrderListVO> voList = new ArrayList<>();
        for (OrderInfo order : result.getRecords()) {
            OrderListVO vo = buildOrderListVO(order);
            voList.add(vo);

            statsMap.merge("total", 1L, Long::sum);
            String s = vo.getStatus();
            if (s != null) {
                switch (s) {
                    case "RUNNING":
                        statsMap.merge("running", 1L, Long::sum);
                        break;
                    case "URGENT":
                        statsMap.merge("urgent", 1L, Long::sum);
                        break;
                    case "DELAYED":
                        statsMap.merge("delayed", 1L, Long::sum);
                        break;
                    case "COMPLETED":
                        statsMap.merge("completed", 1L, Long::sum);
                        break;
                    case "NOT_STARTED":
                        statsMap.merge("notStarted", 1L, Long::sum);
                        break;
                }
            }
        }

        // 如果传入 status 筛选，覆盖 stats 为当前筛选结果（仅统计当前页的 status 分布即可）
        // 实际项目的 stats 应反映全量统计，这里为简化，用当前结果覆盖
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", statsMap.get("total"));
        stats.put("running", statsMap.get("running"));
        stats.put("urgent", statsMap.get("urgent"));
        stats.put("delayed", statsMap.get("delayed"));
        stats.put("completed", statsMap.get("completed"));
        stats.put("notStarted", statsMap.get("notStarted"));

        OrderPageVO pageVO = new OrderPageVO();
        pageVO.setList(voList);
        pageVO.setStats(stats);
        pageVO.setTotal(result.getTotal());
        pageVO.setPage(result.getCurrent());
        pageVO.setSize(result.getSize());
        return pageVO;
    }

    /**
     * 构建台账 VO：复制基础字段后，通过 CpaCalculator 填充派生字段 CPA实时计算
     */
    private OrderListVO buildOrderListVO(OrderInfo order) {
        OrderListVO vo = new OrderListVO();
        BeanUtils.copyProperties(order, vo);

        int cm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
        vo.setNextMilestone(cpaCalculator.calcNextMilestone(cm));
        vo.setNextPlanDate(cpaCalculator.calcNextPlanDate(order.getOrderDate(), cm));
        vo.setDaysRemaining(vo.getNextPlanDate() != null
            ? cpaCalculator.calcDaysRemaining(vo.getNextPlanDate()) : 0);
        vo.setStatus(cpaCalculator.calcStatus(cm,
            vo.getDaysRemaining() != null ? vo.getDaysRemaining() : 0));
        vo.setProgress(cpaCalculator.calcProgress(cm));
        vo.setPlanShipDate(cpaCalculator.calcPlanShipDate(order.getOrderDate()));
        return vo;
    }
}
