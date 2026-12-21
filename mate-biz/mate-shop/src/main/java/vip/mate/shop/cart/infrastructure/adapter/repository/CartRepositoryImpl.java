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
package vip.mate.shop.cart.infrastructure.adapter.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.shop.cart.domain.adapter.repository.ICartRepository;
import vip.mate.shop.cart.infrastructure.dao.CartDao;
import vip.mate.shop.cart.infrastructure.dao.po.CartPO;

import java.util.List;

/** 购物车仓储实现。 */
@Repository
@RequiredArgsConstructor
public class CartRepositoryImpl implements ICartRepository {

    private final CartDao cartDao;

    @Override
    public CartPO findByMemberAndProduct(String memberId, String productId) {
        return cartDao.selectOne(new LambdaQueryWrapper<CartPO>()
                .eq(CartPO::getMemberId, memberId)
                .eq(CartPO::getProductId, productId)
                .last("LIMIT 1"));
    }

    @Override
    public List<CartPO> listByMember(String memberId) {
        return cartDao.selectList(new LambdaQueryWrapper<CartPO>()
                .eq(CartPO::getMemberId, memberId)
                .orderByDesc(CartPO::getCreatedAt));
    }

    @Override
    public void insert(CartPO po) {
        cartDao.insert(po);
    }

    @Override
    public void updateQuantity(String id, int quantity, Integer selected) {
        cartDao.update(null, new LambdaUpdateWrapper<CartPO>()
                .eq(CartPO::getId, id)
                .set(CartPO::getQuantity, quantity)
                .set(selected != null, CartPO::getSelected, selected));
    }

    @Override
    public void updateSelected(String id, int selected) {
        cartDao.update(null, new LambdaUpdateWrapper<CartPO>()
                .eq(CartPO::getId, id)
                .set(CartPO::getSelected, selected));
    }

    @Override
    public void deleteByMemberAndProducts(String memberId, List<String> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return;
        }
        cartDao.delete(new LambdaQueryWrapper<CartPO>()
                .eq(CartPO::getMemberId, memberId)
                .in(CartPO::getProductId, productIds));
    }

    @Override
    public void deleteById(String memberId, String id) {
        cartDao.delete(new LambdaQueryWrapper<CartPO>()
                .eq(CartPO::getId, id)
                .eq(CartPO::getMemberId, memberId));
    }
}
