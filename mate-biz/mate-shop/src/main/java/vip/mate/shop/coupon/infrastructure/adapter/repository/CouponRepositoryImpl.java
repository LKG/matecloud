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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.shop.coupon.domain.adapter.repository.ICouponRepository;
import vip.mate.shop.coupon.infrastructure.dao.CouponDao;
import vip.mate.shop.coupon.infrastructure.dao.MemberCouponDao;
import vip.mate.shop.coupon.infrastructure.dao.po.CouponPO;
import vip.mate.shop.coupon.infrastructure.dao.po.MemberCouponPO;

import java.time.LocalDateTime;
import java.util.List;

/** 优惠券模板仓储实现。 */
@Repository
@RequiredArgsConstructor
public class CouponRepositoryImpl implements ICouponRepository {

    private final CouponDao couponDao;
    private final MemberCouponDao memberCouponDao;

    @Override
    public CouponPO findById(String id) {
        return couponDao.selectById(id);
    }

    @Override
    public List<CouponPO> listAll(String keyword) {
        return couponDao.selectList(new LambdaQueryWrapper<CouponPO>()
                .like(keyword != null && !keyword.isBlank(), CouponPO::getName, keyword)
                .orderByDesc(CouponPO::getCreatedAt));
    }

    @Override
    public List<CouponPO> listReceivable() {
        LocalDateTime now = LocalDateTime.now();
        return couponDao.selectList(new LambdaQueryWrapper<CouponPO>()
                .eq(CouponPO::getStatus, 1)
                .eq(CouponPO::getReceiveType, 0)
                .and(w -> w.eq(CouponPO::getTotalCount, 0)
                        .or().apply("received_count < total_count"))
                // 固定期券须在当前窗口内(time_type=1 相对天数券恒可领)
                .and(w -> w.eq(CouponPO::getTimeType, 1)
                        .or(o -> o.le(CouponPO::getStartAt, now).ge(CouponPO::getEndAt, now)))
                .orderByDesc(CouponPO::getCreatedAt));
    }

    @Override
    public void save(CouponPO po) {
        couponDao.insert(po);
    }

    @Override
    public void update(CouponPO po) {
        couponDao.updateById(po);
    }

    @Override
    public void deleteById(String id) {
        couponDao.deleteById(id);
    }

    @Override
    public int increaseReceived(String couponId) {
        return couponDao.increaseReceived(couponId);
    }

    @Override
    public void decreaseReceived(String couponId) {
        couponDao.decreaseReceived(couponId);
    }

    @Override
    public long countReceived(String couponId, String memberId) {
        return memberCouponDao.selectCount(new LambdaQueryWrapper<MemberCouponPO>()
                .eq(MemberCouponPO::getCouponId, couponId)
                .eq(MemberCouponPO::getMemberId, memberId));
    }
}
