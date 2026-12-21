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
package vip.mate.shop.cart.domain.adapter.repository;

import vip.mate.shop.cart.infrastructure.dao.po.CartPO;

import java.util.List;

/**
 * 购物车仓储端口。购物车是弱领域(无业务不变量, 行即值对象), 直接复用 PO
 * 作为传输结构(与 mate-member 查询侧返回 PO 的既有惯例一致)。
 */
public interface ICartRepository {

    CartPO findByMemberAndProduct(String memberId, String productId);

    List<CartPO> listByMember(String memberId);

    void insert(CartPO po);

    void updateQuantity(String id, int quantity, Integer selected);

    void updateSelected(String id, int selected);

    void deleteByMemberAndProducts(String memberId, List<String> productIds);

    void deleteById(String memberId, String id);
}
