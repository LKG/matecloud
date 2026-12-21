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
package vip.mate.member.member.application.command;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.member.level.application.command.GrowthService;
import vip.mate.member.level.application.command.PointsService;
import vip.mate.member.level.infrastructure.dao.po.GrowthLogPO;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.types.exception.MemberErrorCode;

/** 后台会员管理写操作: 冻结/解冻、积分调整、成长值调整(后者自动定级)。 */
@Service
@RequiredArgsConstructor
public class MemberAdminService {

    private final IMemberRepository memberRepository;
    private final PointsService pointsService;
    private final GrowthService growthService;

    @Transactional
    public void freeze(String memberId) {
        MemberAggregate aggregate = require(memberId);
        aggregate.freeze();
        memberRepository.update(aggregate);
    }

    @Transactional
    public void unfreeze(String memberId) {
        MemberAggregate aggregate = require(memberId);
        aggregate.unfreeze();
        memberRepository.update(aggregate);
    }

    /** 标记/解除"下次登录强制改密"(用于沉睡导入账号加固)。 */
    @Transactional
    public void markRequirePwdChange(String memberId, boolean required) {
        MemberAggregate aggregate = require(memberId);
        aggregate.markRequirePwdChange(required);
        memberRepository.update(aggregate);
    }

    @Transactional
    public PointsService.PointsResult adjustPoints(String memberId, int delta, String remark, String operatorId) {
        return pointsService.change(memberId, delta, PointsLogPO.TYPE_ADMIN, null,
                remark == null ? "后台调整" : remark, operatorId);
    }

    @Transactional
    public GrowthService.GrowthResult adjustGrowth(String memberId, int delta, String remark, String operatorId) {
        return growthService.change(memberId, delta, GrowthLogPO.TYPE_ADMIN, null,
                remark == null ? "后台调整成长值" : remark, operatorId);
    }

    private MemberAggregate require(String memberId) {
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        return aggregate;
    }
}
