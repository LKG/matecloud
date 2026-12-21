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
package vip.mate.member;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * MateCloud 会员服务 — 电商体系的会员底座:
 * C 端注册/登录(Sa-Token 多账号, 与 B 端会话隔离) → 每日签到(连签奖励)
 * → 积分/成长值流水 → 等级自动升级 → 标签画像(预留)。
 *
 * <p>Dual-role: runs standalone (port 9080) or merged into mate-monolith.
 *
 * @author mateaix
 */
@SpringBootApplication(scanBasePackages = "vip.mate.member")
@EnableDiscoveryClient
public class MateMemberApplication {

    public static void main(String[] args) {
        SpringApplication.run(MateMemberApplication.class, args);
    }
}
