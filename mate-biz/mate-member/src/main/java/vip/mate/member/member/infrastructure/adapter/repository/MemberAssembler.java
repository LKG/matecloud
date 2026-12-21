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
package vip.mate.member.member.infrastructure.adapter.repository;

import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.member.infrastructure.dao.po.MemberPO;

/** 会员 PO &lt;-&gt; 实体转换。 */
public final class MemberAssembler {

    private MemberAssembler() {
    }

    public static MemberPO toPO(Member m) {
        MemberPO po = new MemberPO();
        po.setId(m.getId());
        po.setMemberNo(m.getMemberNo());
        po.setUsername(m.getUsername());
        po.setMobile(m.getMobile());
        po.setPassword(m.getPassword());
        po.setEmail(m.getEmail());
        po.setPwdAlgo(m.getPwdAlgo());
        po.setPwdSalt(m.getPwdSalt());
        po.setRequirePwdChange(m.getRequirePwdChange());
        po.setNickname(m.getNickname());
        po.setAvatar(m.getAvatar());
        po.setGender(m.getGender());
        po.setBirthday(m.getBirthday());
        po.setStatus(m.getStatus());
        po.setLevelId(m.getLevelId());
        po.setLevelName(m.getLevelName());
        po.setPoints(m.getPoints());
        po.setGrowth(m.getGrowth());
        po.setRegisterSource(m.getRegisterSource());
        po.setReferee(m.getReferee());
        po.setQq(m.getQq());
        po.setChannel(m.getChannel());
        po.setRealName(m.getRealName());
        po.setIdCard(m.getIdCard());
        po.setIsVip(m.getIsVip());
        po.setVipExpireAt(m.getVipExpireAt());
        po.setLastLoginAt(m.getLastLoginAt());
        po.setLastSignInDate(m.getLastSignInDate());
        po.setContinuousSignDays(m.getContinuousSignDays());
        po.setTotalSignDays(m.getTotalSignDays());
        po.setMakeupCards(m.getMakeupCards());
        po.setRemark(m.getRemark());
        return po;
    }

    public static Member toEntity(MemberPO po) {
        return Member.builder()
                .id(po.getId())
                .memberNo(po.getMemberNo())
                .username(po.getUsername())
                .mobile(po.getMobile())
                .password(po.getPassword())
                .email(po.getEmail())
                .pwdAlgo(po.getPwdAlgo())
                .pwdSalt(po.getPwdSalt())
                .requirePwdChange(po.getRequirePwdChange())
                .nickname(po.getNickname())
                .avatar(po.getAvatar())
                .gender(po.getGender())
                .birthday(po.getBirthday())
                .status(po.getStatus())
                .levelId(po.getLevelId())
                .levelName(po.getLevelName())
                .points(po.getPoints())
                .growth(po.getGrowth())
                .registerSource(po.getRegisterSource())
                .referee(po.getReferee())
                .qq(po.getQq())
                .channel(po.getChannel())
                .realName(po.getRealName())
                .idCard(po.getIdCard())
                .isVip(po.getIsVip())
                .vipExpireAt(po.getVipExpireAt())
                .lastLoginAt(po.getLastLoginAt())
                .lastSignInDate(po.getLastSignInDate())
                .continuousSignDays(po.getContinuousSignDays())
                .totalSignDays(po.getTotalSignDays())
                .makeupCards(po.getMakeupCards())
                .remark(po.getRemark())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }
}
