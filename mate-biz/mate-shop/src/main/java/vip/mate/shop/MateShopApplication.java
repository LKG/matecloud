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
package vip.mate.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * MateCloud 商城服务 — 商品/购物车/优惠券/订单四域:
 * C 端在线下单(模拟支付)开通/续期会员 → 我的订单/我的优惠券;
 * B 端商品、优惠券、订单管理。会员权益发放经 MemberVipPort 委托 mate-member。
 *
 * <p>Dual-role: runs standalone (port 9090) or merged into mate-monolith.
 *
 * @author mateaix
 */
@SpringBootApplication(scanBasePackages = "vip.mate.shop")
@EnableDiscoveryClient
public class MateShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(MateShopApplication.class, args);
    }
}
