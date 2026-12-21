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
package vip.mate.shop.order.domain.adapter.port;

/**
 * 会员开通出站端口 — mate-shop 不依赖 mate-member jar,
 * dubbo 模式经 DubboMemberVipAdapter(IRpcMemberVipService),
 * 单体模式经 mate-monolith LocalMemberVipAdapter 直注应用服务。
 */
public interface MemberVipPort {

    /** 会员昵称(下单冗余, 查不到返回 null 不阻断)。 */
    String memberName(String memberId);

    /** 开通/续期 VIP, 失败抛 BizException(SHPC001)。 */
    void grantVip(String memberId, int days, String source);

    /** 购物赠积分, sourceId=订单号。 */
    void giftPoints(String memberId, int points, String sourceId, String remark);

    /** 发放补签卡(benefit_key=makeup_card 商品履约), 失败抛 BizException(SHPC001)。 */
    void grantMakeupCards(String memberId, int count, String source);
}
