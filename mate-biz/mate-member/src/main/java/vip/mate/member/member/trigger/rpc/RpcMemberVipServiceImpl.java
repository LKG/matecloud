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
package vip.mate.member.member.trigger.rpc;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import vip.mate.api.member.response.MemberBriefResponse;
import vip.mate.api.member.service.IRpcMemberVipService;
import vip.mate.api.rpc.RpcConstants;
import vip.mate.base.result.Result;
import vip.mate.member.member.application.command.MemberVipService;
import vip.mate.member.member.application.query.MemberQueryService;
import vip.mate.member.member.domain.model.entity.Member;

import java.time.LocalDateTime;

/**
 * IRpcMemberVipService 的 Dubbo provider（微服务模式下由 mate-shop 消费）。
 *
 * <p>单体模式（mate.rpc.mode=local）Dubbo 关闭，mate-monolith 的
 * LocalMemberVipAdapter 直接注入 {@link MemberVipService}，本类不生效。
 *
 * @author mateaix
 */
@Slf4j
@DubboService(version = RpcConstants.VERSION, group = RpcConstants.GROUP_MEMBER)
@RequiredArgsConstructor
public class RpcMemberVipServiceImpl implements IRpcMemberVipService {

    private final MemberVipService vipService;
    private final MemberQueryService queryService;

    @Override
    public Result<Boolean> grantVip(String memberId, int days, String source) {
        LocalDateTime expireAt = vipService.grantVip(memberId, days, source);
        log.info("[rpc-member-vip] grantVip memberId={} days={} expireAt={}", memberId, days, expireAt);
        return Result.ok(Boolean.TRUE);
    }

    @Override
    public Result<Boolean> setVipExpire(String memberId, String expireAt) {
        vipService.setVipExpire(memberId, expireAt);
        return Result.ok(Boolean.TRUE);
    }

    @Override
    public Result<Boolean> giftPoints(String memberId, int points, String sourceId, String remark) {
        vipService.giftPoints(memberId, points, sourceId, remark);
        return Result.ok(Boolean.TRUE);
    }

    @Override
    public Result<Boolean> grantMakeupCards(String memberId, int count, String source) {
        vipService.grantMakeupCards(memberId, count, source);
        return Result.ok(Boolean.TRUE);
    }

    @Override
    public Result<MemberBriefResponse> getMemberBrief(String memberId) {
        Member member = queryService.findMember(memberId);
        if (member == null) {
            return Result.fail("MEMB003", "会员不存在");
        }
        MemberBriefResponse brief = new MemberBriefResponse();
        brief.setId(member.getId());
        brief.setMemberNo(member.getMemberNo());
        brief.setNickname(member.getNickname());
        brief.setMobile(member.getMobile());
        brief.setPoints(member.getPoints());
        brief.setIsVip(member.getIsVip());
        brief.setVipExpireAt(member.getVipExpireAt() == null ? null : member.getVipExpireAt().toString());
        brief.setStatus(member.getStatus());
        return Result.ok(brief);
    }
}
