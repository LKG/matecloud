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
import vip.mate.member.level.domain.adapter.repository.IMemberLevelRepository;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.types.exception.MemberErrorCode;

import java.math.BigDecimal;
import java.util.Objects;

/** 会员等级配置 CRUD(后台)。level_no 唯一, 有会员在用的等级不可删。 */
@Service
@RequiredArgsConstructor
public class MemberLevelService {

    private final IMemberLevelRepository memberLevelRepository;
    private final IMemberRepository memberRepository;

    @Transactional
    public String create(MemberLevelCommand cmd) {
        assertLevelNoUnique(cmd.levelNo(), null);
        MemberLevel level = toEntity(cmd);
        memberLevelRepository.save(level);
        return level.getId();
    }

    @Transactional
    public void update(String id, MemberLevelCommand cmd) {
        if (memberLevelRepository.findById(id) == null) {
            throw new BizException(MemberErrorCode.LEVEL_NOT_FOUND);
        }
        assertLevelNoUnique(cmd.levelNo(), id);
        MemberLevel level = toEntity(cmd);
        level.setId(id);
        memberLevelRepository.update(level);
    }

    @Transactional
    public void delete(String id) {
        if (memberLevelRepository.findById(id) == null) {
            throw new BizException(MemberErrorCode.LEVEL_NOT_FOUND);
        }
        if (memberRepository.countByLevelId(id) > 0) {
            throw new BizException(MemberErrorCode.LEVEL_HAS_MEMBERS);
        }
        memberLevelRepository.deleteById(id);
    }

    private void assertLevelNoUnique(Integer levelNo, String excludeId) {
        boolean dup = memberLevelRepository.listAll().stream()
                .anyMatch(l -> Objects.equals(l.getLevelNo(), levelNo) && !Objects.equals(l.getId(), excludeId));
        if (dup) {
            throw new BizException(MemberErrorCode.LEVEL_NO_DUPLICATE);
        }
    }

    private static MemberLevel toEntity(MemberLevelCommand cmd) {
        return MemberLevel.builder()
                .name(cmd.name())
                .levelNo(cmd.levelNo())
                .growthThreshold(cmd.growthThreshold())
                .discountRate(cmd.discountRate() == null ? BigDecimal.TEN : cmd.discountRate())
                .pointsEarnRate(cmd.pointsEarnRate() == null ? BigDecimal.ONE : cmd.pointsEarnRate())
                .privileges(cmd.privileges())
                .isDefault(cmd.isDefault() == null ? 0 : cmd.isDefault())
                .build();
    }

    /** 等级新增/编辑命令。 */
    public record MemberLevelCommand(
            String name,
            Integer levelNo,
            Integer growthThreshold,
            BigDecimal discountRate,
            BigDecimal pointsEarnRate,
            String privileges,
            Integer isDefault) {
    }
}
