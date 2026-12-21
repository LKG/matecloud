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
package vip.mate.member.level.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** 会员等级实体(mate_member_level)。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberLevel {

    private String id;
    private String name;
    private Integer levelNo;
    private Integer growthThreshold;
    /** 10=无折扣 */
    private BigDecimal discountRate;
    /** 积分获取倍率 */
    private BigDecimal pointsEarnRate;
    /** 权益清单 JSON 字符串 */
    private String privileges;
    private Integer isDefault;
}
