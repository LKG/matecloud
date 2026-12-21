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

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.base.result.PageResult;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.member.domain.model.valobj.MemberQuery;
import vip.mate.member.member.infrastructure.dao.MemberDao;
import vip.mate.member.member.infrastructure.dao.po.MemberPO;

import java.time.LocalDate;
import java.util.List;

/** 会员仓储实现: PO&lt;-&gt;聚合转换 + wrapper 条件分页。 */
@Repository
@RequiredArgsConstructor
public class MemberRepositoryImpl implements IMemberRepository {

    private final MemberDao memberDao;

    @Override
    public void save(MemberAggregate aggregate) {
        MemberPO po = MemberAssembler.toPO(aggregate.getMember());
        memberDao.insert(po);
        // 回填雪花 id, 供注册后流水/登录使用
        aggregate.getMember().setId(po.getId());
    }

    @Override
    public void update(MemberAggregate aggregate) {
        memberDao.updateById(MemberAssembler.toPO(aggregate.getMember()));
    }

    @Override
    public MemberAggregate findById(String id) {
        MemberPO po = memberDao.selectById(id);
        return po == null ? null : MemberAggregate.of(MemberAssembler.toEntity(po));
    }

    @Override
    public MemberAggregate findByMobile(String mobile) {
        MemberPO po = memberDao.selectOne(new LambdaQueryWrapper<MemberPO>()
                .eq(MemberPO::getMobile, mobile).last("LIMIT 1"));
        return po == null ? null : MemberAggregate.of(MemberAssembler.toEntity(po));
    }

    @Override
    public MemberAggregate findByUsername(String username) {
        MemberPO po = memberDao.selectOne(new LambdaQueryWrapper<MemberPO>()
                .eq(MemberPO::getUsername, username).last("LIMIT 1"));
        return po == null ? null : MemberAggregate.of(MemberAssembler.toEntity(po));
    }

    @Override
    public MemberAggregate findByEmail(String email) {
        MemberPO po = memberDao.selectOne(new LambdaQueryWrapper<MemberPO>()
                .eq(MemberPO::getEmail, email).last("LIMIT 1"));
        return po == null ? null : MemberAggregate.of(MemberAssembler.toEntity(po));
    }

    @Override
    public boolean existsByMobile(String mobile, String excludeId) {
        return memberDao.selectCount(new LambdaQueryWrapper<MemberPO>()
                .eq(MemberPO::getMobile, mobile)
                .ne(excludeId != null, MemberPO::getId, excludeId)) > 0;
    }

    @Override
    public boolean existsByUsername(String username, String excludeId) {
        if (username == null || username.isBlank()) {
            return false;
        }
        return memberDao.selectCount(new LambdaQueryWrapper<MemberPO>()
                .eq(MemberPO::getUsername, username)
                .ne(excludeId != null, MemberPO::getId, excludeId)) > 0;
    }

    @Override
    public long countByLevelId(String levelId) {
        return memberDao.selectCount(new LambdaQueryWrapper<MemberPO>()
                .eq(MemberPO::getLevelId, levelId));
    }

    @Override
    public PageResult<MemberAggregate> page(MemberQuery query) {
        LambdaQueryWrapper<MemberPO> wrapper = new LambdaQueryWrapper<>();
        if (query.keyword() != null && !query.keyword().isBlank()) {
            String kw = query.keyword().trim();
            wrapper.and(w -> w.like(MemberPO::getNickname, kw)
                    .or().like(MemberPO::getMobile, kw)
                    .or().like(MemberPO::getUsername, kw)
                    .or().like(MemberPO::getMemberNo, kw));
        }
        wrapper.eq(query.status() != null, MemberPO::getStatus, query.status())
                .eq(query.levelId() != null && !query.levelId().isBlank(), MemberPO::getLevelId, query.levelId());
        if (query.beginDate() != null && !query.beginDate().isBlank()) {
            wrapper.ge(MemberPO::getCreatedAt, LocalDate.parse(query.beginDate()).atStartOfDay());
        }
        if (query.endDate() != null && !query.endDate().isBlank()) {
            wrapper.lt(MemberPO::getCreatedAt, LocalDate.parse(query.endDate()).plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(MemberPO::getCreatedAt);

        Page<MemberPO> result = memberDao.selectPage(new Page<>(query.pageNum(), query.pageSize()), wrapper);
        List<MemberAggregate> list = result.getRecords().stream()
                .map(po -> MemberAggregate.of(MemberAssembler.toEntity(po)))
                .toList();
        return PageResult.of(list, result.getTotal());
    }
}
