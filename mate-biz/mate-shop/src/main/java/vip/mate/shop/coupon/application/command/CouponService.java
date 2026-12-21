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
package vip.mate.shop.coupon.application.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.shop.coupon.domain.adapter.repository.ICouponRepository;
import vip.mate.shop.coupon.domain.adapter.repository.IMemberCouponRepository;
import vip.mate.shop.coupon.infrastructure.dao.po.CouponPO;
import vip.mate.shop.coupon.infrastructure.dao.po.MemberCouponPO;
import vip.mate.shop.types.exception.ShopErrorCode;
import vip.mate.starter.distribute.util.SnowflakeUtil;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 优惠券模板后台操作: CRUD/启停/定向发券。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

    private final ICouponRepository couponRepository;
    private final IMemberCouponRepository memberCouponRepository;

    /** 后台列表(keyword 模糊名称)。 */
    public List<CouponPO> list(String keyword) {
        return couponRepository.listAll(keyword);
    }

    @Transactional
    public String create(CouponCommand cmd) {
        validate(cmd);
        CouponPO po = new CouponPO();
        apply(po, cmd);
        po.setReceivedCount(0);
        couponRepository.save(po);
        return po.getId();
    }

    @Transactional
    public void update(String id, CouponCommand cmd) {
        validate(cmd);
        CouponPO exist = couponRepository.findById(id);
        if (exist == null) {
            throw new BizException(ShopErrorCode.COUPON_NOT_FOUND);
        }
        apply(exist, cmd);
        couponRepository.update(exist);
    }

    @Transactional
    public void delete(String id) {
        couponRepository.deleteById(id);
    }

    /** 启停: status 1启用/2停用。 */
    @Transactional
    public void changeStatus(String id, int status) {
        CouponPO exist = couponRepository.findById(id);
        if (exist == null) {
            throw new BizException(ShopErrorCode.COUPON_NOT_FOUND);
        }
        exist.setStatus(status);
        couponRepository.update(exist);
    }

    /** 后台定向发券(source=3): 绕过领取限制, 仍占模板量。 */
    @Transactional
    public int grant(String couponId, List<String> memberIds) {
        CouponPO tpl = couponRepository.findById(couponId);
        if (tpl == null) {
            throw new BizException(ShopErrorCode.COUPON_NOT_FOUND);
        }
        if (Integer.valueOf(2).equals(tpl.getStatus())) {
            throw new BizException(ShopErrorCode.COUPON_OFFLINE);
        }
        int count = 0;
        for (String memberId : memberIds) {
            if (tpl.getPerLimit() != null && tpl.getPerLimit() > 0
                    && couponRepository.countReceived(couponId, memberId) >= tpl.getPerLimit()) {
                continue;
            }
            if (couponRepository.increaseReceived(couponId) == 0) {
                break; // 总量已发完
            }
            memberCouponRepository.insert(newInstance(tpl, memberId, 3));
            count++;
        }
        return count;
    }

    /** 按模板规则生成一条未使用券实例(快照 + 失效时间)。 */
    public static MemberCouponPO newInstance(CouponPO tpl, String memberId, int source) {
        MemberCouponPO po = new MemberCouponPO();
        po.setMemberId(memberId);
        po.setCouponId(tpl.getId());
        po.setCode("SC" + SnowflakeUtil.newSnowflakeId());
        po.setName(tpl.getName());
        po.setCouponType(tpl.getCouponType());
        po.setDiscount(tpl.getDiscount());
        po.setMinAmount(tpl.getMinAmount());
        po.setMaxDiscount(tpl.getMaxDiscount());
        po.setScope(tpl.getScope());
        po.setScopeValues(tpl.getScopeValues());
        po.setSource(source);
        po.setStatus(1);
        LocalDateTime now = LocalDateTime.now();
        po.setExpireAt(Integer.valueOf(2).equals(tpl.getTimeType()) && tpl.getEndAt() != null
                ? tpl.getEndAt()
                : now.plusDays(tpl.getDays() == null ? 30 : tpl.getDays()));
        return po;
    }

    private static void validate(CouponCommand cmd) {
        if (cmd.name() == null || cmd.name().isBlank()) {
            throw new BizException(ShopErrorCode.COUPON_ID_EMPTY.getCode(), "券名称不能为空");
        }
        if (cmd.discount() == null || cmd.discount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ShopErrorCode.COUPON_ID_EMPTY.getCode(), "优惠值须大于0");
        }
        if (Integer.valueOf(2).equals(cmd.couponType())
                && cmd.discount().compareTo(BigDecimal.TEN) >= 0) {
            throw new BizException(ShopErrorCode.COUPON_ID_EMPTY.getCode(), "折扣率须小于10(如8.5=85折)");
        }
    }

    private static void apply(CouponPO po, CouponCommand cmd) {
        po.setName(cmd.name());
        po.setTag(cmd.tag());
        po.setDescText(cmd.descText());
        po.setCouponType(cmd.couponType() == null ? 1 : cmd.couponType());
        po.setDiscount(cmd.discount());
        po.setMinAmount(cmd.minAmount() == null ? BigDecimal.ZERO : cmd.minAmount());
        po.setMaxDiscount(cmd.maxDiscount());
        po.setTotalCount(cmd.totalCount() == null ? 0 : cmd.totalCount());
        po.setPerLimit(cmd.perLimit() == null ? 1 : cmd.perLimit());
        po.setReceiveType(cmd.receiveType() == null ? 0 : cmd.receiveType());
        po.setUserScope(cmd.userScope() == null ? 0 : cmd.userScope());
        po.setTimeType(cmd.timeType() == null ? 1 : cmd.timeType());
        po.setDays(cmd.days());
        po.setStartAt(cmd.startAt());
        po.setEndAt(cmd.endAt());
        po.setScope(cmd.scope() == null ? 0 : cmd.scope());
        po.setScopeValues(cmd.scopeValues());
        po.setStatus(cmd.status() == null ? 1 : cmd.status());
    }

    /** 券模板新增/编辑命令(scopeValues 为 JSON 数组字符串)。 */
    public record CouponCommand(
            String name,
            String tag,
            String descText,
            Integer couponType,
            BigDecimal discount,
            BigDecimal minAmount,
            BigDecimal maxDiscount,
            Integer totalCount,
            Integer perLimit,
            Integer receiveType,
            Integer userScope,
            Integer timeType,
            Integer days,
            LocalDateTime startAt,
            LocalDateTime endAt,
            Integer scope,
            String scopeValues,
            Integer status) {
    }
}
