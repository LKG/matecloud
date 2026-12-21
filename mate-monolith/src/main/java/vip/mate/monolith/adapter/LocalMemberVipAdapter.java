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
package vip.mate.monolith.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vip.mate.member.member.application.command.MemberVipService;
import vip.mate.member.member.application.query.MemberQueryService;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.shop.order.domain.adapter.port.MemberVipPort;

/**
 * In-process implementation of {@link MemberVipPort} for monolith mode —
 * calls mate-member's {@link MemberVipService} directly instead of Dubbo.
 * Microservice mode uses mate-shop's DubboMemberVipAdapter (default).
 *
 * @author mateaix
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mate.rpc.mode", havingValue = "local")
public class LocalMemberVipAdapter implements MemberVipPort {

    private final MemberVipService memberVipService;
    private final MemberQueryService memberQueryService;

    @Override
    public String memberName(String memberId) {
        try {
            Member member = memberQueryService.findMember(memberId);
            if (member == null) {
                return null;
            }
            return member.getNickname() != null ? member.getNickname() : member.getMobile();
        } catch (Exception e) {
            log.warn("[monolith] memberName lookup failed, memberId={}", memberId, e);
            return null;
        }
    }

    @Override
    public void grantVip(String memberId, int days, String source) {
        memberVipService.grantVip(memberId, days, source);
    }

    @Override
    public void giftPoints(String memberId, int points, String sourceId, String remark) {
        memberVipService.giftPoints(memberId, points, sourceId, remark);
    }

    @Override
    public void grantMakeupCards(String memberId, int count, String source) {
        memberVipService.grantMakeupCards(memberId, count, source);
    }
}
