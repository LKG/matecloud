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
package vip.mate.member.level.infrastructure.adapter.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.member.level.domain.adapter.repository.IMemberLevelRepository;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.level.infrastructure.dao.MemberLevelDao;
import vip.mate.member.level.infrastructure.dao.po.MemberLevelPO;

import java.util.List;

/** 会员等级仓储实现。 */
@Repository
@RequiredArgsConstructor
public class MemberLevelRepositoryImpl implements IMemberLevelRepository {

    private final MemberLevelDao memberLevelDao;

    @Override
    public void save(MemberLevel level) {
        MemberLevelPO po = toPO(level);
        memberLevelDao.insert(po);
        // 回填雪花 id, 供 create 返回及后续关联使用(对齐 MemberRepositoryImpl.save 先例)
        level.setId(po.getId());
    }

    @Override
    public void update(MemberLevel level) {
        memberLevelDao.updateById(toPO(level));
    }

    @Override
    public void deleteById(String id) {
        memberLevelDao.deleteById(id);
    }

    @Override
    public MemberLevel findById(String id) {
        MemberLevelPO po = memberLevelDao.selectById(id);
        return po == null ? null : toEntity(po);
    }

    @Override
    public List<MemberLevel> listAll() {
        return memberLevelDao.selectList(new LambdaQueryWrapper<MemberLevelPO>()
                        .orderByAsc(MemberLevelPO::getLevelNo))
                .stream().map(MemberLevelRepositoryImpl::toEntity).toList();
    }

    @Override
    public MemberLevel findDefault() {
        MemberLevelPO po = memberLevelDao.selectOne(new LambdaQueryWrapper<MemberLevelPO>()
                .eq(MemberLevelPO::getIsDefault, 1).last("LIMIT 1"));
        if (po != null) {
            return toEntity(po);
        }
        // 无标记时退化为最低级
        return memberLevelDao.selectList(new LambdaQueryWrapper<MemberLevelPO>()
                        .orderByAsc(MemberLevelPO::getLevelNo).last("LIMIT 1"))
                .stream().findFirst().map(MemberLevelRepositoryImpl::toEntity).orElse(null);
    }

    private static MemberLevelPO toPO(MemberLevel l) {
        MemberLevelPO po = new MemberLevelPO();
        po.setId(l.getId());
        po.setName(l.getName());
        po.setLevelNo(l.getLevelNo());
        po.setGrowthThreshold(l.getGrowthThreshold());
        po.setDiscountRate(l.getDiscountRate());
        po.setPointsEarnRate(l.getPointsEarnRate());
        po.setPrivileges(l.getPrivileges());
        po.setIsDefault(l.getIsDefault());
        return po;
    }

    private static MemberLevel toEntity(MemberLevelPO po) {
        return MemberLevel.builder()
                .id(po.getId())
                .name(po.getName())
                .levelNo(po.getLevelNo())
                .growthThreshold(po.getGrowthThreshold())
                .discountRate(po.getDiscountRate())
                .pointsEarnRate(po.getPointsEarnRate())
                .privileges(po.getPrivileges())
                .isDefault(po.getIsDefault())
                .build();
    }
}
