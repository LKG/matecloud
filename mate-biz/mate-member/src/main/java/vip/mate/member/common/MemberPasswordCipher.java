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
package vip.mate.member.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 会员密码处理: 传输层 AES-CFB 解密(与 mate-auth 同款约定) + 存储层 BCrypt。
 *
 * <p>前端 C 端页面本期不做, 故 E2E 直传明文时 {@link #resolve} 会解密失败并回退原值,
 * 行为可预期; 生产接前端时按 {@code transport-key} 加密即走解密分支。
 *
 * @author mateaix
 */
@Slf4j
@Component
public class MemberPasswordCipher {

    private static final String TRANSFORMATION = "AES/CFB/NoPadding";

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
    private final byte[] transportKey;

    public MemberPasswordCipher(
            @Value("${mate.security.transport-key:mate9x!K#2qL8pZw}") String key) {
        this.transportKey = key.getBytes(StandardCharsets.UTF_8);
    }

    /** 生成 BCrypt 存储哈希。 */
    public String encode(String rawPassword) {
        return bcrypt.encode(rawPassword);
    }

    /** 校验明文与存储哈希。 */
    public boolean matches(String rawPassword, String hash) {
        return hash != null && bcrypt.matches(rawPassword, hash);
    }

    /**
     * 历史 MD5+salt 兼容校验。
     *
     * <p>dic_frame_user 原始拼接算法未知, 故依次尝试常见拼法, 命中任意一种即判定通过:
     * <ol>
     *   <li>MD5(raw + salt)</li>
     *   <li>MD5(salt + raw)</li>
     *   <li>MD5(MD5(raw) + salt)</li>
     *   <li>MD5(raw + salt) 大写</li>
     *   <li>MD5(raw)（salt 为空时）</li>
     * </ol>
     * 命中后由调用方在首登成功时把哈希覆写为 BCrypt 并清空 salt, 完成渐进升级。
     */
    public boolean matchesLegacyMd5(String rawPassword, String salt, String storedHash) {
        if (rawPassword == null || storedHash == null || storedHash.length() != 32) {
            return false;
        }
        String s = salt == null ? "" : salt;
        String[] candidates = {
                md5Hex(rawPassword + s),
                md5Hex(s + rawPassword),
                md5Hex(md5Hex(rawPassword) + s),
                md5Hex(rawPassword + s).toUpperCase(),
                md5Hex(rawPassword),
        };
        for (String c : candidates) {
            if (c.equalsIgnoreCase(storedHash)) {
                return true;
            }
        }
        return false;
    }

    /** 计算 32 位小写 MD5 十六进制。 */
    public static String md5Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("MD5 unavailable", e);
        }
    }

    /**
     * 解析请求携带的密码: 尝试 AES-CFB 解密, 失败则视为明文直传并原样返回。
     */
    public String resolve(String carried) {
        if (carried == null || carried.isBlank()) {
            return carried;
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(transportKey, "AES"),
                    new IvParameterSpec(transportKey));
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(carried));
            String plain = new String(decrypted, StandardCharsets.UTF_8);
            // 明文密码不应含控制字符, 出现则判定解密结果无效, 回退原值
            if (plain.chars().allMatch(c -> c >= 32 && c < 127)) {
                return plain;
            }
        } catch (Exception e) {
            log.debug("[member] password not AES-encrypted, treating as plaintext: {}", e.getMessage());
        }
        return carried;
    }
}
