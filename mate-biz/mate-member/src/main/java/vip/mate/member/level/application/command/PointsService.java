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
package vip.mate.member.level.application.command;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.member.level.infrastructure.dao.PointsLogDao;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.types.exception.MemberErrorCode;

/**
 * 积分变动单一入口 — 余额校验 + 流水(仅追加) + 会员行更新在同一事务内完成。
 */
@Service
@RequiredArgsConstructor
public class PointsService {

    private final IMemberRepository memberRepository;
    private final PointsLogDao pointsLogDao;

    @Transactional
    public PointsResult change(String memberId, int delta, int type, String sourceId,
                               String remark, String operatorId) {
        if (delta == 0) {
            throw new BizException(MemberErrorCode.CHANGE_POINTS_EMPTY);
        }
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        int after = aggregate.applyPoints(delta);

        PointsLogPO log = new PointsLogPO();
        log.setMemberId(memberId);
        log.setMemberName(aggregate.getMember().getNickname());
        log.setChangeType(type);
        log.setChangePoints(delta);
        log.setBalanceAfter(after);
        log.setSourceId(sourceId);
        log.setRemark(remark);
        log.setOperatorId(operatorId);
        pointsLogDao.insert(log);

        memberRepository.update(aggregate);
        return new PointsResult(delta, after);
    }

    public record PointsResult(int change, int balanceAfter) {
    }
}
