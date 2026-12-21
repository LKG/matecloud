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
package vip.mate.member.member.domain.adapter.repository;

import vip.mate.base.result.PageResult;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.member.domain.model.valobj.MemberQuery;

/** 会员仓储端口。 */
public interface IMemberRepository {

    void save(MemberAggregate aggregate);

    void update(MemberAggregate aggregate);

    MemberAggregate findById(String id);

    MemberAggregate findByMobile(String mobile);

    MemberAggregate findByUsername(String username);

    MemberAggregate findByEmail(String email);

    boolean existsByMobile(String mobile, String excludeId);

    boolean existsByUsername(String username, String excludeId);

    long countByLevelId(String levelId);

    PageResult<MemberAggregate> page(MemberQuery query);
}
