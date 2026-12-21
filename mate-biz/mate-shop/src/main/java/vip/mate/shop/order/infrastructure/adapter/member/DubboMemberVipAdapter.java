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
package vip.mate.shop.order.infrastructure.adapter.member;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import vip.mate.api.member.response.MemberBriefResponse;
import vip.mate.api.member.service.IRpcMemberVipService;
import vip.mate.api.rpc.RpcConstants;
import vip.mate.base.exception.BizException;
import vip.mate.base.result.Result;
import vip.mate.shop.order.domain.adapter.port.MemberVipPort;
import vip.mate.shop.types.exception.ShopErrorCode;

/**
 * 微服务模式: 经 Dubbo 调 mate-member 的 IRpcMemberVipService。
 * 单体模式由 mate-monolith LocalMemberVipAdapter 顶替(mate.rpc.mode=local)。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "mate.rpc.mode", havingValue = "dubbo", matchIfMissing = true)
public class DubboMemberVipAdapter implements MemberVipPort {

    @DubboReference(version = RpcConstants.VERSION, group = RpcConstants.GROUP_MEMBER,
            timeout = RpcConstants.DEFAULT_TIMEOUT, retries = RpcConstants.NO_RETRY, check = false)
    private IRpcMemberVipService rpcMemberVipService;

    @Override
    public String memberName(String memberId) {
        try {
            Result<MemberBriefResponse> result = rpcMemberVipService.getMemberBrief(memberId);
            if (result == null || !Boolean.TRUE.equals(result.getSuccess()) || result.getData() == null) {
                return null;
            }
            MemberBriefResponse data = result.getData();
            return data.getNickname() != null ? data.getNickname() : data.getMobile();
        } catch (Exception e) {
            // 昵称仅做冗余展示, RPC 抖动不阻断下单
            log.warn("[shop] getMemberBrief failed, memberId={}", memberId, e);
            return null;
        }
    }

    @Override
    public void grantVip(String memberId, int days, String source) {
        unwrap(rpcMemberVipService.grantVip(memberId, days, source), "grantVip");
    }

    @Override
    public void giftPoints(String memberId, int points, String sourceId, String remark) {
        unwrap(rpcMemberVipService.giftPoints(memberId, points, sourceId, remark), "giftPoints");
    }

    @Override
    public void grantMakeupCards(String memberId, int count, String source) {
        unwrap(rpcMemberVipService.grantMakeupCards(memberId, count, source), "grantMakeupCards");
    }

    private static void unwrap(Result<Boolean> result, String op) {
        if (result == null || !Boolean.TRUE.equals(result.getSuccess())) {
            throw new BizException(ShopErrorCode.MEMBER_RPC_FAILED.getCode(),
                    ShopErrorCode.MEMBER_RPC_FAILED.getMessage() + "(" + op + ")");
        }
    }
}
