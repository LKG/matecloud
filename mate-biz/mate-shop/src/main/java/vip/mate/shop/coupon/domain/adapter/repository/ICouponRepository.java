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

import vip.mate.shop.coupon.infrastructure.dao.po.CouponPO;

import java.util.List;

/** 优惠券模板仓储端口(弱领域, 直接以 PO 流转)。 */
public interface ICouponRepository {

    CouponPO findById(String id);

    List<CouponPO> listAll(String keyword);

    /** C 端领券中心候选: receive_type=0 且启用, 未超发、在固定期窗口内。 */
    List<CouponPO> listReceivable();

    void save(CouponPO po);

    void update(CouponPO po);

    void deleteById(String id);

    /**
     * 原子占量: received_count+1(WHERE 启用且未超发)。
     *
     * @return 影响行数, 0 = 已领完/已停用
     */
    int increaseReceived(String couponId);

    /** 领取后落库失败时的回退。 */
    void decreaseReceived(String couponId);

    long countReceived(String couponId, String memberId);
}
