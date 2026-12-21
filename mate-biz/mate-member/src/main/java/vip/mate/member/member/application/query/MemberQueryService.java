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
package vip.mate.member.member.application.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vip.mate.base.result.PageResult;
import vip.mate.member.level.domain.adapter.repository.IMemberLevelRepository;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.level.infrastructure.dao.PointsLogDao;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.member.domain.model.valobj.MemberQuery;
import vip.mate.member.member.infrastructure.dao.MemberLoginLogDao;
import vip.mate.member.member.infrastructure.dao.po.MemberLoginLogPO;
import vip.mate.member.signin.infrastructure.dao.SignInDao;
import vip.mate.member.signin.infrastructure.dao.po.SignInPO;

import java.time.LocalDate;
import java.util.List;

/** 会员域读服务: 会员分页/详情、签到记录、积分流水、等级列表。 */
@Service
@RequiredArgsConstructor
public class MemberQueryService {

    private final IMemberRepository memberRepository;
    private final IMemberLevelRepository memberLevelRepository;
    private final SignInDao signInDao;
    private final PointsLogDao pointsLogDao;
    private final MemberLoginLogDao memberLoginLogDao;

    public PageResult<Member> pageMembers(MemberQuery query) {
        PageResult<MemberAggregate> page = memberRepository.page(query);
        List<Member> list = page.getList().stream().map(MemberAggregate::getMember).toList();
        return PageResult.of(list, page.getTotal());
    }

    public Member findMember(String id) {
        MemberAggregate aggregate = memberRepository.findById(id);
        return aggregate == null ? null : aggregate.getMember();
    }

    public List<MemberLevel> listLevels() {
        return memberLevelRepository.listAll();
    }

    public PageResult<SignInPO> pageSignInRecords(String memberId, String beginDate, String endDate,
                                                  int pageNum, int pageSize) {
        LambdaQueryWrapper<SignInPO> wrapper = new LambdaQueryWrapper<SignInPO>()
                .eq(memberId != null && !memberId.isBlank(), SignInPO::getMemberId, memberId)
                .orderByDesc(SignInPO::getSignDate);
        if (beginDate != null && !beginDate.isBlank()) {
            wrapper.ge(SignInPO::getSignDate, LocalDate.parse(beginDate));
        }
        if (endDate != null && !endDate.isBlank()) {
            wrapper.le(SignInPO::getSignDate, LocalDate.parse(endDate));
        }
        Page<SignInPO> result = signInDao.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public PageResult<PointsLogPO> pagePointsLogs(String memberId, Integer changeType,
                                                  int pageNum, int pageSize) {
        LambdaQueryWrapper<PointsLogPO> wrapper = new LambdaQueryWrapper<PointsLogPO>()
                .eq(memberId != null && !memberId.isBlank(), PointsLogPO::getMemberId, memberId)
                .eq(changeType != null, PointsLogPO::getChangeType, changeType)
                .orderByDesc(PointsLogPO::getCreatedAt);
        Page<PointsLogPO> result = pointsLogDao.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public PageResult<MemberLoginLogPO> pageMemberLoginLogs(String memberId, String mobile,
                                                            String beginDate, String endDate,
                                                            int pageNum, int pageSize) {
        LambdaQueryWrapper<MemberLoginLogPO> wrapper = new LambdaQueryWrapper<MemberLoginLogPO>()
                .eq(memberId != null && !memberId.isBlank(), MemberLoginLogPO::getMemberId, memberId)
                .eq(mobile != null && !mobile.isBlank(), MemberLoginLogPO::getMobile, mobile)
                .orderByDesc(MemberLoginLogPO::getCreatedAt);
        if (beginDate != null && !beginDate.isBlank()) {
            wrapper.ge(MemberLoginLogPO::getCreatedAt, LocalDate.parse(beginDate).atStartOfDay());
        }
        if (endDate != null && !endDate.isBlank()) {
            wrapper.lt(MemberLoginLogPO::getCreatedAt, LocalDate.parse(endDate).plusDays(1).atStartOfDay());
        }
        Page<MemberLoginLogPO> result = memberLoginLogDao.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(result.getRecords(), result.getTotal());
    }
}
