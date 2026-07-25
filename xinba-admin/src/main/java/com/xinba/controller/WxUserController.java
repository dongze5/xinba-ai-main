package com.xinba.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.xinba.common.core.domain.R;
import com.xinba.common.core.domain.model.LoginUser;
import com.xinba.common.log.annotation.Log;
import com.xinba.common.log.enums.BusinessType;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.system.domain.vo.SysOssVo;
import com.xinba.system.domain.vo.SysUserVo;
import com.xinba.system.service.ISysOssService;
import com.xinba.system.service.ISysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 微信小程序用户接口兼容控制器
 *
 * @author Antigravity
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/user")
public class WxUserController {

    private final ISysUserService userService;
    private final ISysOssService ossService;
    private final RedissonClient redissonClient;

    @Value("${wechat.xcx.appid:}")
    private String xcxAppid;

    @Value("${wechat.xcx.secret:}")
    private String xcxSecret;

    private static final String WX_TOKEN_CACHE_KEY = "wx:xcx:access_token";
    private static final String WX_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
    private static final String WX_PHONE_URL = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=%s";

    /**
     * 获取小程序当前登录用户信息
     */
    @GetMapping("/info")
    public R<Map<String, Object>> getUserInfo() {
        StpUtil.checkLogin();

        LoginUser loginUser = LoginHelper.getLoginUser();
        SysUserVo user = userService.selectUserById(loginUser.getUserId());
        if (ObjectUtil.isNull(user)) {
            return R.fail("未查找到对应的用户信息");
        }

        // 将 avatar oss_id 翻译为真实 URL
        String avatarUrl = null;
        if (ObjectUtil.isNotNull(user.getAvatar())) {
            SysOssVo oss = ossService.getById(user.getAvatar());
            if (ObjectUtil.isNotNull(oss)) {
                avatarUrl = oss.getUrl();
            }
        }

        Map<String, Object> map = new HashMap<>();
        map.put("userId", user.getUserId());
        map.put("username", user.getUserName());
        map.put("nickname", user.getNickName());
        map.put("avatar", avatarUrl);
        map.put("phonenumber", user.getPhonenumber());
        map.put("sex", user.getSex());
        map.put("userBalance", user.getUserBalance());
        map.put("points", user.getPoints());

        return R.ok(map);
    }

    /**
     * 绑定微信手机号
     * 前端通过 open-type="getPhoneNumber" 获取 code，传给此接口解密真实手机号
     */
    @PostMapping("/bindPhone")
    public R<Void> bindPhone(@RequestBody Map<String, String> body) {
        StpUtil.checkLogin();

        String code = body.get("code");
        if (StrUtil.isBlank(code)) {
            return R.fail("缺少手机号授权code");
        }

        // 1. 获取微信 access_token
        String accessToken = getWxAccessToken();
        if (StrUtil.isBlank(accessToken)) {
            return R.fail("获取微信access_token失败");
        }

        // 2. 调用微信 getuserphonenumber 接口
        String url = String.format(WX_PHONE_URL, accessToken);
        String respBody = HttpUtil.post(url, JSONUtil.createObj().set("code", code).toString());
        JSONObject resp = JSONUtil.parseObj(respBody);

        int errcode = resp.getInt("errcode", -1);
        if (errcode != 0) {
            log.error("微信获取手机号失败: {}", respBody);
            return R.fail("获取手机号失败：" + resp.getStr("errmsg"));
        }

        // 3. 提取手机号
        JSONObject phoneInfo = resp.getJSONObject("phone_info");
        String phoneNumber = phoneInfo.getStr("phoneNumber");
        if (StrUtil.isBlank(phoneNumber)) {
            return R.fail("未能获取到手机号");
        }

        // 4. 更新当前用户手机号
        Long userId = LoginHelper.getUserId();
        userService.updateUserPhone(userId, phoneNumber);

        return R.ok();
    }

    /**
     * 注销当前账号（用户主动注销，软删除 + 清理会话）
     */
    @Log(title = "用户账号", businessType = BusinessType.DELETE)
    @DeleteMapping("/cancelAccount")
    public R<Void> cancelAccount() {
        StpUtil.checkLogin();
        Long userId = LoginHelper.getUserId();
        if (ObjectUtil.isNull(userId)) {
            return R.fail("未登录");
        }
        // 防止超管误删
        if (LoginHelper.isSuperAdmin(userId)) {
            return R.fail("超级管理员账号不支持注销");
        }
        // 软删除用户：@TableLogic 写 del_flag=1，同时清用户-角色/用户-岗位关联
        int rows = userService.deleteUserById(userId);
        if (rows < 1) {
            return R.fail("注销失败，请稍后再试");
        }
        // 清理当前会话
        StpUtil.logout();
        return R.ok();
    }

    /**
     * 获取微信小程序 access_token（Redis 缓存，过期前自动刷新）
     */
    private String getWxAccessToken() {
        RBucket<String> bucket = redissonClient.getBucket(WX_TOKEN_CACHE_KEY);
        String token = bucket.get();
        if (StrUtil.isNotBlank(token)) {
            return token;
        }

        // 缓存失效，重新获取
        String url = String.format(WX_TOKEN_URL, xcxAppid, xcxSecret);
        String respBody = HttpUtil.get(url);
        JSONObject resp = JSONUtil.parseObj(respBody);

        token = resp.getStr("access_token");
        int expiresIn = resp.getInt("expires_in", 7200);
        if (StrUtil.isBlank(token)) {
            log.error("获取微信access_token失败: {}", respBody);
            return null;
        }

        // 提前 5 分钟过期，避免边界问题
        bucket.set(token, Duration.ofSeconds(expiresIn - 300));
        return token;
    }
}
