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
package vip.mate.shop.order.domain.adapter.repository;

import vip.mate.shop.order.domain.model.aggregate.OrderAggregate;

import java.util.List;

/** 订单仓储端口。 */
public interface IOrderRepository {

    /** 保存主表+明细(明细回填 orderId), 返回订单ID。 */
    String save(OrderAggregate aggregate);

    /** 主表+明细装配; 不存在返回 null。 */
    OrderAggregate findById(String id);

    /** 状态机等字段更新(仅主表)。 */
    void update(OrderAggregate aggregate);

    /** 会员订单列表(status null=全部, 新→旧)。 */
    List<OrderAggregate> listByMember(String memberId, Integer status);

    /** 后台列表(orderNo/memberName 模糊, status null=全部)。 */
    List<OrderAggregate> listForAdmin(String keyword, Integer status);

    /** 会员是否存在已支付/已完成订单(新老用户口径, 券 user_scope 领取校验用)。 */
    boolean existsPaidOrder(String memberId);
}
