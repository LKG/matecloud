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
package vip.mate.api.member.service;

import vip.mate.api.member.response.MemberBriefResponse;
import vip.mate.base.result.Result;

/**
 * Dubbo RPC interface for member VIP / points operations, provided by
 * mate-member and consumed by mate-shop (order fulfillment).
 *
 * <p>Monolith mode (mate.rpc.mode=local) is served by LocalMemberVipAdapter
 * in mate-monolith, mirroring the mate-auth port pattern.
 *
 * @author mateaix
 */
public interface IRpcMemberVipService {

    /**
     * 开通/续期 VIP：is_vip=1, vip_expire_at = max(now, 现值) + days 天。
     *
     * @param memberId 会员ID
     * @param days     续期天数(>0)
     * @param source   来源描述(订单号等, 记入备注)
     */
    Result<Boolean> grantVip(String memberId, int days, String source);

    /**
     * 后台直接设置 VIP 到期时间。
     *
     * @param memberId  会员ID
     * @param expireAt  ISO 时间串(yyyy-MM-ddTHH:mm:ss)；null=清除VIP
     */
    Result<Boolean> setVipExpire(String memberId, String expireAt);

    /**
     * 购物赠积分（订单支付成功后调用，change_type=2）。
     */
    Result<Boolean> giftPoints(String memberId, int points, String sourceId, String remark);

    /**
     * 下单前校验/展示用的会员简要信息。
     */
    Result<MemberBriefResponse> getMemberBrief(String memberId);
}
