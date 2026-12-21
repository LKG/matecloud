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
package vip.mate.shop.coupon.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import vip.mate.shop.coupon.infrastructure.dao.po.CouponPO;

@Mapper
public interface CouponDao extends BaseMapper<CouponPO> {

    /** 原子占量: 仅启用中且未超发(0=不限量)时 +1, 防并发超发。 */
    @Update("UPDATE mate_shop_coupon SET received_count = received_count + 1 "
            + "WHERE id = #{id} AND deleted = 0 AND status = 1 "
            + "AND (total_count = 0 OR received_count < total_count)")
    int increaseReceived(@Param("id") String id);

    @Update("UPDATE mate_shop_coupon SET received_count = received_count - 1 "
            + "WHERE id = #{id} AND received_count > 0")
    int decreaseReceived(@Param("id") String id);
}
