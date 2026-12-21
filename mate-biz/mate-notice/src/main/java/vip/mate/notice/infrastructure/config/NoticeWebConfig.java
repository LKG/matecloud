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
package vip.mate.notice.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Slf4j
@Configuration
public class NoticeWebConfig implements WebMvcConfigurer {

    @Value("${mate.gateway.internal.secret:}")
    private String gatewaySecret;
    @Value("${mate.gateway.internal.signature-required:true}")
    private boolean signatureRequired;
    @Value("${mate.gateway.internal.timestamp-skew-ms:300000}")
    private long timestampSkewMs;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        if (signatureRequired && (gatewaySecret == null || gatewaySecret.isBlank())) {
            log.error("[notice][security] 网关签名校验已开启但 mate.gateway.internal.secret 未配置, "
                    + "所有 /api/v1/notice/** 请求都将被拒绝; 请配置 MATE_GATEWAY_INTERNAL_SECRET 与网关一致");
        }
        registry.addInterceptor(new NoticeAuthInterceptor(gatewaySecret, timestampSkewMs, signatureRequired))
                // 日历内容/提醒接口只信任网关注入的身份头(单体模式由 MonolithHeaderRelayFilter 注入)
                .addPathPatterns("/api/v1/notice/**", "/api/v1/calendar/**")
                // 公共挂历页: 电影/图书今日推荐允许匿名读取(无侧边栏公共入口), 提醒接口仍需登录身份
                .excludePathPatterns("/api/v1/calendar/movie/today", "/api/v1/calendar/book/today");
    }
}
