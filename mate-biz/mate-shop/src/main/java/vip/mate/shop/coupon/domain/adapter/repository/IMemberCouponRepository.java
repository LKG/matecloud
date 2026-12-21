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
package vip.mate.shop.coupon.domain.adapter.repository;

import vip.mate.shop.coupon.infrastructure.dao.po.MemberCouponPO;

import java.util.List;

/** 会员券实例仓储端口(弱领域, 直接以 PO 流转)。 */
public interface IMemberCouponRepository {

    MemberCouponPO findById(String id);

    /** status: 1未用/2已用/3过期, null=全部。 */
    List<MemberCouponPO> listByMember(String memberId, Integer status);

    void insert(MemberCouponPO po);

    /** 原子核销: status 1→2(WHERE status=1 且未过期), 返回影响行数。 */
    int markUsed(String id, String orderId);

    /** 订单取消回退: status 2→1。 */
    void release(String id);

    /** 惰性过期: 把该会员已过 expire_at 的未用券置为 status=3。 */
    int expireOverdue(String memberId);
}
