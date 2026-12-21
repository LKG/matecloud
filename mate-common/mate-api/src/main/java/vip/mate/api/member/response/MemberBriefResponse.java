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
package vip.mate.api.member.response;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员简要信息 RPC 响应（mate-shop 下单校验/展示用，避免透全量 Member）。
 *
 * @author mateaix
 */
@Data
public class MemberBriefResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String memberNo;
    private String nickname;
    private String mobile;
    /** 可用积分 */
    private Integer points;
    /** 1=VIP */
    private Integer isVip;
    /** VIP 到期时间 ISO 字符串(yyyy-MM-ddTHH:mm:ss)，NULL=非VIP或历史长期VIP */
    private String vipExpireAt;
    /** 1正常/2冻结/3注销 */
    private Integer status;
}
