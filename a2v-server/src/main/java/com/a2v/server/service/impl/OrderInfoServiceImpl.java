package com.a2v.server.service.impl;

import com.a2v.common.dto.OrderInfoDTO;
import com.a2v.common.vo.OrderListVO;
import com.a2v.common.vo.OrderPageVO;
import com.a2v.server.entity.OrderInfo;
import com.a2v.server.exception.BusinessException;
import com.a2v.server.mapper.OrderInfoMapper;
import com.a2v.server.service.ChecklistItemService;
import com.a2v.server.service.CpaVersionService;
import com.a2v.server.service.OrderInfoService;
import com.a2v.server.websocket.WebSocketPushService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderInfoServiceImpl extends ServiceImpl<OrderInfoMapper, OrderInfo> implements OrderInfoService {

    @Autowired
    private OrderInfoMapper orderInfoMapper;

    @Autowired
    private ChecklistItemService checklistItemService;

    @Autowired
    private CpaVersionService cpaVersionService;

    @Autowired
    private CpaCalculatorImpl cpaCalculatorImpl;

    @Autowired
    private WebSocketPushService webSocketPushService;

    /**
     * 新建订单：写入 order_info → 自动生成 29 条跟单明细（status=NOT_STARTED）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean addOrder(OrderInfoDTO dto) {
        OrderInfo order = new OrderInfo();
        order.setId(UUID.randomUUID().toString().replace("-", ""));
        order.setContract(dto.getContract());
        order.setPo(dto.getPo());
        order.setCategory(dto.getCategory());
        order.setRegion(dto.getRegion());
        order.setProduct(dto.getProduct());
        order.setQty(dto.getQty());
        order.setFactory(dto.getFactory());
        order.setRep(dto.getRep());
        order.setPm(dto.getPm());
        order.setCpaVersionId(dto.getCpaVersionId());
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
            webSocketPushService.pushOrderListChanged();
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
        if (dto.getCpaVersionId() != null) {
            order.setCpaVersionId(dto.getCpaVersionId());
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
            webSocketPushService.pushOrderListChanged();
            webSocketPushService.pushOrderUpdated(id);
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
            webSocketPushService.pushOrderListChanged();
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
     * 每行记录附带 CPA 派生字段及状态统计。
     * 由于 status 和 urgency 排序依赖 CPA 派生字段，Java 层后处理。
     */
    @Override
    public OrderPageVO pageOrder(int page, int pageSize, String status, String keyword,
                                 String category, String region, String rep, String sortBy) {
        log.info("分页查询订单: page={}, size={}, keyword={}, status={}, sortBy={}", page, pageSize, keyword, status, sortBy);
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
        // 精确筛选（DB 层）
        if (StringUtils.hasText(category)) {
            wrapper.eq(OrderInfo::getCategory, category);
        }
        if (StringUtils.hasText(region)) {
            wrapper.eq(OrderInfo::getRegion, region);
        }
        if (StringUtils.hasText(rep)) {
            wrapper.eq(OrderInfo::getRep, rep);
        }

        // status 中 COMPLETED/NOT_STARTED 可下推到 DB
        boolean needJavaFilter = false;
        if (StringUtils.hasText(status)) {
            switch (status) {
                case "COMPLETED":
                    wrapper.eq(OrderInfo::getCurrentMilestone, 8);
                    break;
                case "NOT_STARTED":
                    wrapper.eq(OrderInfo::getCurrentMilestone, 0);
                    break;
                default:
                    needJavaFilter = true;
                    break;
            }
        }

        // DB 默认排序
        boolean needJavaSort = false;
        if (StringUtils.hasText(sortBy)) {
            switch (sortBy) {
                case "orderDateDesc":
                    wrapper.orderByDesc(OrderInfo::getOrderDate);
                    break;
                case "orderDateAsc":
                    wrapper.orderByAsc(OrderInfo::getOrderDate);
                    break;
                case "shipDate":
                case "shipDateDesc":
                    wrapper.orderByDesc(OrderInfo::getShipDate);
                    break;
                case "contractAsc":
                    wrapper.orderByAsc(OrderInfo::getContract);
                    break;
                case "contractDesc":
                    wrapper.orderByDesc(OrderInfo::getContract);
                    break;
                case "urgency":
                    needJavaSort = true;
                    wrapper.orderByDesc(OrderInfo::getUpdatedAt);
                    break;
                default:
                    wrapper.orderByDesc(OrderInfo::getUpdatedAt);
                    break;
            }
        } else {
            wrapper.orderByDesc(OrderInfo::getUpdatedAt);
        }

        // 查询全部匹配记录（不分页）
        List<OrderInfo> allOrders = orderInfoMapper.selectList(wrapper);

        // 预加载 CPA 版本名称，避免 N+1 查询
        Set<Long> versionIds = allOrders.stream()
            .map(OrderInfo::getCpaVersionId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> versionNameMap = new HashMap<>();
        for (Long vid : versionIds) {
            com.a2v.server.entity.CpaVersion cv = cpaVersionService.getById(vid);
            if (cv != null) {
                versionNameMap.put(vid, cv.getName());
            }
        }

        // 构建全部 VO
        List<OrderListVO> allVOs = new ArrayList<>();
        for (OrderInfo order : allOrders) {
            allVOs.add(buildOrderListVO(order, versionNameMap));
        }

        // Java 层 status 过滤 (RUNNING/URGENT/DELAYED)
        if (needJavaFilter) {
            String filterStatus = status;
            allVOs = allVOs.stream()
                .filter(vo -> filterStatus.equals(vo.getStatus()))
                .collect(Collectors.toList());
        }

        // Java 层排序 (urgency)
        if (needJavaSort && "urgency".equals(sortBy)) {
            allVOs.sort(Comparator.comparing(
                vo -> vo.getDaysRemaining() != null ? vo.getDaysRemaining() : Long.MAX_VALUE));
        }

        // Java 层分页
        long total = allVOs.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, allVOs.size());
        List<OrderListVO> pageVOs = fromIndex < total
            ? allVOs.subList(fromIndex, toIndex)
            : new ArrayList<>();

        // 基于全部过滤后 VO 统计 stats
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("running", allVOs.stream().filter(vo -> "RUNNING".equals(vo.getStatus())).count());
        stats.put("urgent", allVOs.stream().filter(vo -> "URGENT".equals(vo.getStatus())).count());
        stats.put("delayed", allVOs.stream().filter(vo -> "DELAYED".equals(vo.getStatus())).count());
        stats.put("completed", allVOs.stream().filter(vo -> "COMPLETED".equals(vo.getStatus())).count());
        stats.put("notStarted", allVOs.stream().filter(vo -> "NOT_STARTED".equals(vo.getStatus())).count());

        OrderPageVO pageVO = new OrderPageVO();
        pageVO.setList(pageVOs);
        pageVO.setStats(stats);
        pageVO.setTotal(total);
        pageVO.setPage((long) page);
        pageVO.setSize((long) pageSize);
        return pageVO;
    }

    /**
     * 构建台账 VO：复制基础字段后，通过 CpaCalculator 填充派生字段 CPA实时计算
     */
    private OrderListVO buildOrderListVO(OrderInfo order) {
        return buildOrderListVO(order, Collections.emptyMap());
    }

    private OrderListVO buildOrderListVO(OrderInfo order, Map<Long, String> versionNameMap) {
        OrderListVO vo = new OrderListVO();
        BeanUtils.copyProperties(order, vo);

        int cm = order.getCurrentMilestone() != null ? order.getCurrentMilestone() : 0;
        Long cpaVerId = order.getCpaVersionId();

        // 填充 CPA 版本名称（优先从预加载 Map 取，未命中则单独查询）
        if (cpaVerId != null) {
            String name = versionNameMap.get(cpaVerId);
            if (name == null && !versionNameMap.containsKey(cpaVerId)) {
                com.a2v.server.entity.CpaVersion cpaVer = cpaVersionService.getById(cpaVerId);
                name = cpaVer != null ? cpaVer.getName() : null;
            }
            vo.setCpaVersionName(name);
        }
        vo.setNextMilestone(cpaCalculatorImpl.calcNextMilestone(cm, cpaVerId));
        vo.setNextPlanDate(cpaCalculatorImpl.calcNextPlanDate(order.getOrderDate(), cm, cpaVerId));
        vo.setDaysRemaining(vo.getNextPlanDate() != null
            ? cpaCalculatorImpl.calcDaysRemaining(vo.getNextPlanDate()) : 0);
        vo.setStatus(cpaCalculatorImpl.calcStatus(cm,
            vo.getDaysRemaining() != null ? vo.getDaysRemaining() : 0));
        vo.setProgress(cpaCalculatorImpl.calcProgress(cm));
        vo.setPlanShipDate(cpaCalculatorImpl.calcPlanShipDate(order.getOrderDate(), cpaVerId));
        return vo;
    }
}
