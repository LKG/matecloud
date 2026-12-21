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
package vip.mate.shop.order.domain.adapter.port;

/**
 * 支付出站端口。当前仅 MockPaymentAdapter(同步确认成功, 生成模拟流水号),
 * 后续接入微信/支付宝时新增实现并按 payType 路由即可。
 */
public interface PaymentPort {

    /** 支付确认: 返回支付流水号; 失败抛 BizException(SHPC002)。 */
    String confirm(String orderNo, String payType);
}
