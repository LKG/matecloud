/*
 * Copyright (c) 2024-2026 Beijing Daotiandi Technology Co., Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package vip.mate.shop.order.infrastructure.adapter.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.shop.order.domain.adapter.repository.IOrderRepository;
import vip.mate.shop.order.domain.model.aggregate.OrderAggregate;
import vip.mate.shop.order.infrastructure.dao.OrderDao;
import vip.mate.shop.order.infrastructure.dao.OrderItemDao;
import vip.mate.shop.order.infrastructure.dao.po.OrderItemPO;
import vip.mate.shop.order.infrastructure.dao.po.OrderPO;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 订单仓储实现(主表+明细批量装配)。 */
@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements IOrderRepository {

    private final OrderDao orderDao;
    private final OrderItemDao orderItemDao;

    @Override
    public String save(OrderAggregate aggregate) {
        OrderPO po = OrderAssembler.toPO(aggregate);
        orderDao.insert(po);
        aggregate.setId(po.getId());
        for (vip.mate.shop.order.domain.model.entity.OrderItem item : aggregate.getItems()) {
            OrderItemPO itemPO = OrderAssembler.toItemPO(item);
            itemPO.setOrderId(po.getId());
            orderItemDao.insert(itemPO);
            item.setId(itemPO.getId());
            item.setOrderId(po.getId());
        }
        return po.getId();
    }

    @Override
    public OrderAggregate findById(String id) {
        OrderPO po = orderDao.selectById(id);
        if (po == null) {
            return null;
        }
        return OrderAssembler.toAggregate(po, orderItemDao.selectList(
                new LambdaQueryWrapper<OrderItemPO>().eq(OrderItemPO::getOrderId, id)));
    }

    @Override
    public void update(OrderAggregate aggregate) {
        orderDao.updateById(OrderAssembler.toPO(aggregate));
    }

    @Override
    public List<OrderAggregate> listByMember(String memberId, Integer status) {
        return assemble(orderDao.selectList(new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getMemberId, memberId)
                .eq(status != null, OrderPO::getStatus, status)
                .orderByDesc(OrderPO::getCreatedAt)));
    }

    @Override
    public List<OrderAggregate> listForAdmin(String keyword, Integer status) {
        return assemble(orderDao.selectList(new LambdaQueryWrapper<OrderPO>()
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(OrderPO::getOrderNo, keyword).or().like(OrderPO::getMemberName, keyword))
                .eq(status != null, OrderPO::getStatus, status)
                .orderByDesc(OrderPO::getCreatedAt)));
    }

    @Override
    public boolean existsPaidOrder(String memberId) {
        // 命中 idx_order_member_status (member_id, status)
        return orderDao.selectCount(new LambdaQueryWrapper<OrderPO>()
                .eq(OrderPO::getMemberId, memberId)
                .in(OrderPO::getStatus, List.of(1, 2))) > 0;
    }

    /** 批量取明细, 免 N+1。 */
    private List<OrderAggregate> assemble(List<OrderPO> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Map<String, List<OrderItemPO>> itemsByOrder = orderItemDao.selectList(
                        new LambdaQueryWrapper<OrderItemPO>()
                                .in(OrderItemPO::getOrderId, orders.stream().map(OrderPO::getId).toList()))
                .stream().collect(Collectors.groupingBy(OrderItemPO::getOrderId));
        return orders.stream()
                .map(o -> OrderAssembler.toAggregate(o,
                        itemsByOrder.getOrDefault(o.getId(), List.of())))
                .toList();
    }
}
