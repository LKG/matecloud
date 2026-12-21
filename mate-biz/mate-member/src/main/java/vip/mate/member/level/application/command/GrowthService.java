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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.member.level.domain.adapter.repository.IMemberLevelRepository;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.level.infrastructure.dao.GrowthLogDao;
import vip.mate.member.level.infrastructure.dao.po.GrowthLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.types.exception.MemberErrorCode;

import java.util.Comparator;
import java.util.Objects;

/**
 * 成长值变动单一入口 — 流水 + 会员行更新 + 按阈值自动定级(只升不降)同事务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GrowthService {

    private final IMemberRepository memberRepository;
    private final IMemberLevelRepository memberLevelRepository;
    private final GrowthLogDao growthLogDao;

    @Transactional
    public GrowthResult change(String memberId, int delta, int type, String sourceId,
                               String remark, String operatorId) {
        if (delta == 0) {
            throw new BizException(MemberErrorCode.CHANGE_POINTS_EMPTY);
        }
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        int after = aggregate.applyGrowth(delta);

        // 自动定级: 取 growth_threshold <= 当前成长值 的最高级
        MemberLevel target = resolveLevel(after);
        String beforeLevelId = aggregate.getMember().getLevelId();
        boolean upgraded = target != null && !Objects.equals(target.getId(), beforeLevelId);
        if (upgraded) {
            aggregate.upgradeLevel(target.getId(), target.getName());
        }

        GrowthLogPO logRow = new GrowthLogPO();
        logRow.setMemberId(memberId);
        logRow.setMemberName(aggregate.getMember().getNickname());
        logRow.setChangeType(type);
        logRow.setChangeGrowth(delta);
        logRow.setBalanceAfter(after);
        logRow.setSourceId(sourceId);
        logRow.setRemark(remark);
        logRow.setOperatorId(operatorId);
        growthLogDao.insert(logRow);

        memberRepository.update(aggregate);
        if (upgraded) {
            log.info("[member] 会员升级 memberId={} {} -> {}", memberId, beforeLevelId, target.getName());
        }
        return new GrowthResult(delta, after, upgraded,
                target == null ? null : target.getName());
    }

    /** 新会员定级(注册调用): 按初始成长值匹配等级 */
    public MemberLevel resolveLevel(int growth) {
        return memberLevelRepository.listAll().stream()
                .filter(l -> l.getGrowthThreshold() != null && l.getGrowthThreshold() <= growth)
                .max(Comparator.comparingInt(MemberLevel::getLevelNo))
                .orElseGet(() -> memberLevelRepository.findDefault());
    }

    public record GrowthResult(int change, int growthAfter, boolean upgraded, String levelName) {
    }
}
