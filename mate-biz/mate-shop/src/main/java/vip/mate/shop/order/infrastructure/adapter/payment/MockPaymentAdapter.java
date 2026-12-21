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
package vip.mate.shop.order.infrastructure.adapter.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vip.mate.shop.order.domain.adapter.port.PaymentPort;

import java.util.UUID;

/** 模拟支付: 同步确认成功并返回模拟流水号(接真实支付时替换/新增实现)。 */
@Slf4j
@Component
public class MockPaymentAdapter implements PaymentPort {

    @Override
    public String confirm(String orderNo, String payType) {
        String tradeNo = "MOCK" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        log.info("[shop] mock payment confirmed orderNo={} payType={} tradeNo={}", orderNo, payType, tradeNo);
        return tradeNo;
    }
}
