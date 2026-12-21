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
package vip.mate.shop.cart.application.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.shop.cart.domain.adapter.repository.ICartRepository;
import vip.mate.shop.cart.infrastructure.dao.po.CartPO;
import vip.mate.shop.product.domain.adapter.repository.IProductRepository;
import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 购物车编排: 加购(合并数量)/改数量/勾选/删除/列表(联商品装配)。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final ICartRepository cartRepository;
    private final IProductRepository productRepository;

    @Transactional
    public void add(String memberId, String productId, int quantity) {
        if (quantity < 1 || quantity > 999) {
            throw new BizException(ShopErrorCode.QUANTITY_INVALID);
        }
        Product product = productRepository.findById(productId);
        if (product == null) {
            throw new BizException(ShopErrorCode.PRODUCT_NOT_FOUND);
        }
        if (!product.onSale()) {
            throw new BizException(ShopErrorCode.PRODUCT_OFF_SHELF);
        }
        CartPO exist = cartRepository.findByMemberAndProduct(memberId, productId);
        if (exist == null) {
            CartPO po = new CartPO();
            po.setMemberId(memberId);
            po.setProductId(productId);
            po.setQuantity(quantity);
            po.setSelected(1);
            cartRepository.insert(po);
        } else {
            cartRepository.updateQuantity(exist.getId(),
                    Math.min(exist.getQuantity() + quantity, 999), null);
        }
    }

    @Transactional
    public void update(String memberId, String cartId, Integer quantity, Integer selected) {
        CartPO po = ownedCart(memberId, cartId);
        if (quantity != null) {
            if (quantity < 1 || quantity > 999) {
                throw new BizException(ShopErrorCode.QUANTITY_INVALID);
            }
            cartRepository.updateQuantity(po.getId(), quantity, selected);
        } else if (selected != null) {
            cartRepository.updateSelected(po.getId(), selected);
        }
    }

    @Transactional
    public void remove(String memberId, String cartId) {
        ownedCart(memberId, cartId);
        cartRepository.deleteById(memberId, cartId);
    }

    /** 列表: 购物车行 + 商品快照装配, 下架商品标记 invalid。 */
    public List<CartView> list(String memberId) {
        List<CartPO> rows = cartRepository.listByMember(memberId);
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<String, Product> products = productRepository.findByIds(
                        rows.stream().map(CartPO::getProductId).distinct().toList())
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        return rows.stream().map(row -> {
            Product p = products.get(row.getProductId());
            boolean valid = p != null && p.onSale();
            BigDecimal price = p == null ? BigDecimal.ZERO : p.getPrice();
            return new CartView(
                    row.getId(), row.getProductId(),
                    p == null ? "(商品已删除)" : p.getName(),
                    p == null ? null : p.getCoverUrl(),
                    p == null ? null : p.getType(),
                    price,
                    row.getQuantity(), row.getSelected(),
                    valid,
                    price.multiply(BigDecimal.valueOf(row.getQuantity())));
        }).toList();
    }

    private CartPO ownedCart(String memberId, String cartId) {
        CartPO po = cartRepository.listByMember(memberId).stream()
                .filter(c -> c.getId().equals(cartId)).findFirst()
                .orElseThrow(() -> new BizException(ShopErrorCode.PRODUCT_NOT_FOUND.getCode(), "购物车行不存在"));
        return po;
    }

    /** 购物车行视图(行 + 商品快照)。 */
    public record CartView(
            String cartId,
            String productId,
            String productName,
            String coverUrl,
            Integer productType,
            BigDecimal price,
            Integer quantity,
            Integer selected,
            boolean valid,
            BigDecimal subtotal) {
    }
}
