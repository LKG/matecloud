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
package vip.mate.shop.coupon.infrastructure.adapter.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.shop.coupon.domain.adapter.repository.IMemberCouponRepository;
import vip.mate.shop.coupon.infrastructure.dao.MemberCouponDao;
import vip.mate.shop.coupon.infrastructure.dao.po.MemberCouponPO;

import java.time.LocalDateTime;
import java.util.List;

/** 会员券实例仓储实现。 */
@Repository
@RequiredArgsConstructor
public class MemberCouponRepositoryImpl implements IMemberCouponRepository {

    private final MemberCouponDao memberCouponDao;

    @Override
    public MemberCouponPO findById(String id) {
        return memberCouponDao.selectById(id);
    }

    @Override
    public List<MemberCouponPO> listByMember(String memberId, Integer status) {
        return memberCouponDao.selectList(new LambdaQueryWrapper<MemberCouponPO>()
                .eq(MemberCouponPO::getMemberId, memberId)
                .eq(status != null, MemberCouponPO::getStatus, status)
                .orderByDesc(MemberCouponPO::getCreatedAt));
    }

    @Override
    public void insert(MemberCouponPO po) {
        memberCouponDao.insert(po);
    }

    @Override
    public int markUsed(String id, String orderId) {
        return memberCouponDao.update(null, new LambdaUpdateWrapper<MemberCouponPO>()
                .eq(MemberCouponPO::getId, id)
                .eq(MemberCouponPO::getStatus, 1)
                .gt(MemberCouponPO::getExpireAt, LocalDateTime.now())
                .set(MemberCouponPO::getStatus, 2)
                .set(MemberCouponPO::getOrderId, orderId)
                .set(MemberCouponPO::getUsedAt, LocalDateTime.now()));
    }

    @Override
    public void release(String id) {
        memberCouponDao.update(null, new LambdaUpdateWrapper<MemberCouponPO>()
                .eq(MemberCouponPO::getId, id)
                .eq(MemberCouponPO::getStatus, 2)
                .set(MemberCouponPO::getStatus, 1)
                .set(MemberCouponPO::getOrderId, null)
                .set(MemberCouponPO::getUsedAt, null));
    }

    @Override
    public int expireOverdue(String memberId) {
        return memberCouponDao.update(null, new LambdaUpdateWrapper<MemberCouponPO>()
                .eq(MemberCouponPO::getMemberId, memberId)
                .eq(MemberCouponPO::getStatus, 1)
                .le(MemberCouponPO::getExpireAt, LocalDateTime.now())
                .set(MemberCouponPO::getStatus, 3));
    }
}
