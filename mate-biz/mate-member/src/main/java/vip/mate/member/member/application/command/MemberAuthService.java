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
package vip.mate.member.member.application.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.member.common.MemberPasswordCipher;
import vip.mate.member.common.StpMemberUtil;
import vip.mate.member.level.application.command.GrowthService;
import vip.mate.member.level.application.command.PointsService;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.level.infrastructure.dao.po.GrowthLogPO;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.types.exception.MemberErrorCode;
import vip.mate.starter.distribute.util.SnowflakeUtil;

import java.util.regex.Pattern;

/**
 * C 端注册/登录编排 —— 校验 → 聚合落库 → 注册赠送(积分+成长值+定级) → 颁发会员独立 token。
 *
 * <p>密码经 {@link MemberPasswordCipher} 传输解密后以 BCrypt 存储; 会话走
 * {@link StpMemberUtil} 的 member 账号体系, 与 B 端 admin 完全隔离。
 *
 * @author mateaix
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberAuthService {

    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$");
    /** 自定义帐号名: 仅字母/数字/下划线(不含特殊字符), 且不得为纯数字。 */
    private static final Pattern ACCOUNT = Pattern.compile("^[A-Za-z0-9_]+$");
    private static final Pattern DIGITS = Pattern.compile("^\\d+$");

    private final IMemberRepository memberRepository;
    private final MemberPasswordCipher passwordCipher;
    private final PointsService pointsService;
    private final GrowthService growthService;

    @Value("${mate.member.register.gift-points:100}")
    private int giftPoints;

    @Value("${mate.member.register.gift-growth:100}")
    private int giftGrowth;

    @Transactional
    public MemberAuthResult register(RegisterCommand cmd) {
        if (cmd.mobile() == null || !MOBILE.matcher(cmd.mobile()).matches()) {
            throw new BizException(MemberErrorCode.MOBILE_INVALID);
        }
        String rawPwd = passwordCipher.resolve(cmd.password());
        if (rawPwd == null || rawPwd.length() < 6 || rawPwd.length() > 20) {
            throw new BizException(MemberErrorCode.PASSWORD_WEAK);
        }
        if (memberRepository.existsByMobile(cmd.mobile(), null)) {
            throw new BizException(MemberErrorCode.MOBILE_REGISTERED);
        }
        // 帐号名必填: 用户未填则按注册方式前缀 + 手机号自动生成
        String username = cmd.username();
        boolean manual = username != null && !username.isBlank();
        if (manual) {
            username = username.trim();
            // 自定义帐号: 禁特殊字符(仅字母/数字/下划线), 且不能为纯数字
            if (!ACCOUNT.matcher(username).matches() || DIGITS.matcher(username).matches()) {
                throw new BizException(MemberErrorCode.ACCOUNT_INVALID);
            }
        } else {
            username = autoUsername(cmd.registerType(), cmd.mobile());
        }
        if (memberRepository.existsByUsername(username, null)) {
            throw new BizException(MemberErrorCode.USERNAME_REGISTERED);
        }
        String email = trimToNull(cmd.email());
        if (email != null && !EMAIL.matcher(email).matches()) {
            throw new BizException(MemberErrorCode.EMAIL_INVALID);
        }

        String id = SnowflakeUtil.newSnowflakeId();
        Member member = Member.builder()
                .id(id)
                .memberNo(SnowflakeUtil.newSnowflakeId())
                .mobile(cmd.mobile())
                .username(username)
                .password(passwordCipher.encode(rawPwd))
                .pwdAlgo("BCRYPT")
                .requirePwdChange(0)
                .email(email)
                .referee(trimToNull(cmd.referee()))
                .qq(trimToNull(cmd.qq()))
                .channel(trimToNull(cmd.channel()))
                .nickname(resolveNickname(cmd.nickname(), cmd.mobile()))
                .gender(0)
                .registerSource(cmd.registerSource() == null ? "app" : cmd.registerSource())
                .build();

        MemberAggregate aggregate = MemberAggregate.register(member);
        MemberLevel defaultLevel = growthService.resolveLevel(0);
        if (defaultLevel != null) {
            aggregate.upgradeLevel(defaultLevel.getId(), defaultLevel.getName());
        }
        memberRepository.save(aggregate);

        // 注册赠送: 积分 + 成长值(成长值变动会自动触发定级)
        if (giftPoints > 0) {
            pointsService.change(id, giftPoints, PointsLogPO.TYPE_REGISTER_GIFT, id, "注册赠送积分", id);
        }
        if (giftGrowth > 0) {
            growthService.change(id, giftGrowth, GrowthLogPO.TYPE_REGISTER_GIFT, id, "注册赠送成长值", id);
        }

        StpMemberUtil.login(id);
        StpMemberUtil.stampProfile(member.getNickname(), member.getUsername(), member.getMobile());
        log.info("[member] 注册成功 memberId={} username={} mobile={}", id, username, cmd.mobile());
        return new MemberAuthResult(StpMemberUtil.tokenName(), StpMemberUtil.tokenValue(),
                StpMemberUtil.tokenTimeout(), memberRepository.findById(id).getMember(), false);
    }

    @Transactional
    public MemberAuthResult loginByAccount(LoginCommand cmd) {
        String account = cmd.resolvedAccount();
        if (account == null || account.isBlank()) {
            throw new BizException(MemberErrorCode.MOBILE_INVALID);
        }
        // 智能推测登录键: 含 @ → 邮箱; 纯数字 → 手机号; 其余 → 帐号名(未命中回退手机号)
        MemberAggregate aggregate;
        if (account.contains("@")) {
            aggregate = memberRepository.findByEmail(account);
        } else if (DIGITS.matcher(account).matches()) {
            aggregate = memberRepository.findByMobile(account);
            if (aggregate == null) {
                aggregate = memberRepository.findByUsername(account);
            }
        } else {
            aggregate = memberRepository.findByUsername(account);
            if (aggregate == null) {
                aggregate = memberRepository.findByMobile(account);
            }
        }
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.LOGIN_FAILED);
        }
        aggregate.assertLoginable();
        Member m = aggregate.getMember();
        String rawPwd = passwordCipher.resolve(cmd.password());
        if (m.getPassword() == null) {
            throw new BizException(MemberErrorCode.PASSWORD_NOT_SET);
        }
        boolean ok;
        if (aggregate.isLegacyMd5()) {
            // 历史 MD5+salt: 多拼法兼容校验, 通过则首登自动升级为 BCrypt
            ok = passwordCipher.matchesLegacyMd5(rawPwd, m.getPwdSalt(), m.getPassword());
            if (ok) {
                aggregate.upgradeToBcrypt(passwordCipher.encode(rawPwd));
                log.info("[member] 历史 MD5 账号首登自动升级 memberId={}", m.getId());
            }
        } else {
            ok = passwordCipher.matches(rawPwd, m.getPassword());
        }
        if (!ok) {
            throw new BizException(MemberErrorCode.LOGIN_FAILED);
        }
        aggregate.touchLogin();
        memberRepository.update(aggregate);

        boolean remember = Boolean.TRUE.equals(cmd.remember());
        StpMemberUtil.login(m.getId(), remember);
        StpMemberUtil.stampProfile(m.getNickname(), m.getUsername(), m.getMobile());
        // 强制改密标记(后台对沉睡导入账号加固): 登录后前端据此引导改密
        boolean needChange = aggregate.pwdChangeRequired();
        log.info("[member] 登录成功 memberId={} needPwdChange={}", m.getId(), needChange);
        return new MemberAuthResult(StpMemberUtil.tokenName(), StpMemberUtil.tokenValue(),
                StpMemberUtil.tokenTimeout(), aggregate.getMember(), needChange);
    }

    /** 个人中心改密: 校验旧密码(兼容 MD5) → 写 BCrypt → 清除强制改密标记。 */
    @Transactional
    public void changePassword(String memberId, String oldPassword, String newPassword) {
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        Member m = aggregate.getMember();
        String oldPlain = passwordCipher.resolve(oldPassword);
        boolean ok = aggregate.isLegacyMd5()
                ? passwordCipher.matchesLegacyMd5(oldPlain, m.getPwdSalt(), m.getPassword())
                : passwordCipher.matches(oldPlain, m.getPassword());
        if (!ok) {
            throw new BizException(MemberErrorCode.LOGIN_FAILED);
        }
        String newPlain = passwordCipher.resolve(newPassword);
        if (newPlain == null || newPlain.length() < 6 || newPlain.length() > 20) {
            throw new BizException(MemberErrorCode.PASSWORD_WEAK);
        }
        aggregate.changePassword(passwordCipher.encode(newPlain));
        memberRepository.update(aggregate);
    }

    /** 个人中心资料更新(null 字段不改动)。 */
    @Transactional
    public Member updateProfile(String memberId, ProfileCommand cmd) {
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        Member m = aggregate.getMember();
        if (cmd.nickname() != null) {
            m.setNickname(cmd.nickname());
        }
        if (cmd.avatar() != null) {
            m.setAvatar(cmd.avatar());
        }
        if (cmd.gender() != null) {
            m.setGender(cmd.gender());
        }
        if (cmd.birthday() != null) {
            m.setBirthday(cmd.birthday());
        }
        if (cmd.qq() != null) {
            m.setQq(trimToNull(cmd.qq()));
        }
        if (cmd.email() != null) {
            String email = trimToNull(cmd.email());
            if (email != null && !EMAIL.matcher(email).matches()) {
                throw new BizException(MemberErrorCode.EMAIL_INVALID);
            }
            m.setEmail(email);
        }
        memberRepository.update(aggregate);
        return m;
    }

    /** 按注册方式生成自动帐号名(前缀 + 手机号)。 */
    private static String autoUsername(String registerType, String mobile) {
        String prefix = switch (registerType == null ? "QUICK" : registerType.toUpperCase()) {
            case "WECHAT_MP", "WECHAT", "WX" -> "wechat_mp_";
            case "BAIDU" -> "baidu_";
            case "QQ" -> "qq_";
            default -> "q_";
        };
        return prefix + mobile;
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String resolveNickname(String nickname, String mobile) {
        if (nickname != null && !nickname.isBlank()) {
            return nickname.trim();
        }
        return "会员" + mobile.substring(mobile.length() - 4);
    }

    /** 注册/登录统一返回: 会员独立 token + 会员信息 + 是否需强制改密。 */
    public record MemberAuthResult(
            String tokenName,
            String tokenValue,
            long expiresIn,
            Member member,
            boolean pwdChangeRequired) {
    }
}
