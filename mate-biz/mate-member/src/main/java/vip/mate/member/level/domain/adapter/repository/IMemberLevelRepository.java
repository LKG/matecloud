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
package vip.mate.member.level.domain.adapter.repository;

import vip.mate.member.level.domain.model.entity.MemberLevel;

import java.util.List;

/** 会员等级仓储端口。 */
public interface IMemberLevelRepository {

    void save(MemberLevel level);

    void update(MemberLevel level);

    void deleteById(String id);

    MemberLevel findById(String id);

    /** 全部等级, 按 level_no 升序 */
    List<MemberLevel> listAll();

    MemberLevel findDefault();
}
