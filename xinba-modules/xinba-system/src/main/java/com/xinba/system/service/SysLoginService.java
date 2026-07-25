package com.xinba.system.service;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.lock.annotation.Lock4j;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.model.AuthUser;
import me.zhyd.oauth.config.AuthConfig;
import me.zhyd.oauth.model.AuthCallback;
import me.zhyd.oauth.model.AuthResponse;
import me.zhyd.oauth.model.AuthToken;
import me.zhyd.oauth.request.AuthRequest;
import me.zhyd.oauth.request.AuthWechatMiniProgramRequest;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.xinba.system.domain.bo.SysUserBo;
import com.xinba.system.domain.bo.SysDeptBo;
import com.xinba.common.core.enums.UserType;
import com.xinba.common.core.constant.CacheConstants;
import com.xinba.common.core.constant.Constants;
import com.xinba.common.core.constant.SystemConstants;
import com.xinba.common.core.constant.TenantConstants;
import com.xinba.common.core.domain.dto.PostDTO;
import com.xinba.common.core.domain.dto.RoleDTO;
import com.xinba.common.core.domain.model.LoginUser;
import com.xinba.common.core.enums.LoginType;
import com.xinba.common.core.exception.ServiceException;
import com.xinba.common.core.exception.user.UserException;
import com.xinba.common.core.utils.*;
import com.xinba.common.log.event.LogininforEvent;
import com.xinba.common.mybatis.helper.DataPermissionHelper;
import com.xinba.common.redis.utils.RedisUtils;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.common.tenant.exception.TenantException;
import com.xinba.common.tenant.helper.TenantHelper;
import com.xinba.system.domain.SysUser;
import com.xinba.system.domain.bo.SysSocialBo;
import com.xinba.system.domain.vo.*;
import com.xinba.system.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;

/**
 * 登录校验方法
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Slf4j
@Service
public class SysLoginService {

    @Value("${user.password.maxRetryCount}")
    private Integer maxRetryCount;

    @Value("${user.password.lockTime}")
    private Integer lockTime;

    private final ISysTenantService tenantService;
    private final ISysPermissionService permissionService;
    private final ISysSocialService sysSocialService;
    private final ISysRoleService roleService;
    private final ISysDeptService deptService;
    private final ISysPostService postService;
    private final SysUserMapper userMapper;
    private final ISysUserService userService;

    @Value("${wechat.xcx.appid:}")
    private String xcxAppid;

    @Value("${wechat.xcx.secret:}")
    private String xcxSecret;

    @Value("${wechat.xcx.tenant-id:000000}")
    private String xcxTenantId;



    /**
     * 绑定第三方用户
     *
     * @param authUserData 授权响应实体
     */
    @Lock4j
    public void socialRegister(AuthUser authUserData) {
        String authId = authUserData.getSource() + authUserData.getUuid();
        // 第三方用户信息
        SysSocialBo bo = BeanUtil.toBean(authUserData, SysSocialBo.class);
        BeanUtil.copyProperties(authUserData.getToken(), bo);
        Long userId = LoginHelper.getUserId();
        bo.setUserId(userId);
        bo.setAuthId(authId);
        bo.setOpenId(authUserData.getUuid());
        bo.setUserName(authUserData.getUsername());
        bo.setNickName(authUserData.getNickname());
        List<SysSocialVo> checkList = sysSocialService.selectByAuthId(authId);
        if (CollUtil.isNotEmpty(checkList)) {
            throw new ServiceException("此三方账号已经被绑定!");
        }
        // 查询是否已经绑定用户
        SysSocialBo params = new SysSocialBo();
        params.setUserId(userId);
        params.setSource(bo.getSource());
        List<SysSocialVo> list = sysSocialService.queryList(params);
        if (CollUtil.isEmpty(list)) {
            // 没有绑定用户, 新增用户信息
            sysSocialService.insertByBo(bo);
        } else {
            // 更新用户信息
            bo.setId(list.get(0).getId());
            sysSocialService.updateByBo(bo);
            // 如果要绑定的平台账号已经被绑定过了 是否抛异常自行决断
            // throw new ServiceException("此平台账号已经被绑定!");
        }
    }


    /**
     * 退出登录
     */
    public void logout() {
        try {
            LoginUser loginUser = LoginHelper.getLoginUser();
            if (ObjectUtil.isNull(loginUser)) {
                return;
            }
            if (TenantHelper.isEnable() && LoginHelper.isSuperAdmin()) {
                // 超级管理员 登出清除动态租户
                TenantHelper.clearDynamic();
            }
            recordLogininfor(loginUser.getTenantId(), loginUser.getUsername(), Constants.LOGOUT, MessageUtils.message("user.logout.success"));
        } catch (NotLoginException ignored) {
        } finally {
            try {
                StpUtil.logout();
            } catch (NotLoginException ignored) {
            }
        }
    }

    /**
     * 记录登录信息
     *
     * @param tenantId 租户ID
     * @param username 用户名
     * @param status   状态
     * @param message  消息内容
     */
    public void recordLogininfor(String tenantId, String username, String status, String message) {
        LogininforEvent logininforEvent = new LogininforEvent();
        logininforEvent.setTenantId(tenantId);
        logininforEvent.setUsername(username);
        logininforEvent.setStatus(status);
        logininforEvent.setMessage(message);
        logininforEvent.setRequest(ServletUtils.getRequest());
        SpringUtils.context().publishEvent(logininforEvent);
    }

    /**
     * 构建登录用户
     */
    public LoginUser buildLoginUser(SysUserVo user) {
        LoginUser loginUser = new LoginUser();
        Long userId = user.getUserId();
        loginUser.setTenantId(user.getTenantId());
        loginUser.setUserId(userId);
        loginUser.setDeptId(user.getDeptId());
        loginUser.setUsername(user.getUserName());
        loginUser.setNickname(user.getNickName());
        loginUser.setUserType(user.getUserType());
        loginUser.setMenuPermission(permissionService.getMenuPermission(userId));
        loginUser.setRolePermission(permissionService.getRolePermission(userId));
        if (ObjectUtil.isNotNull(user.getDeptId())) {
            Opt<SysDeptVo> deptOpt = Opt.of(user.getDeptId()).map(deptService::selectDeptById);
            loginUser.setDeptName(deptOpt.map(SysDeptVo::getDeptName).orElse(StringUtils.EMPTY));
            loginUser.setDeptCategory(deptOpt.map(SysDeptVo::getDeptCategory).orElse(StringUtils.EMPTY));
        }
        List<SysRoleVo> roles = roleService.selectRolesByUserId(userId);
        List<SysPostVo> posts = postService.selectPostsByUserId(userId);
        loginUser.setRoles(BeanUtil.copyToList(roles, RoleDTO.class));
        loginUser.setPosts(BeanUtil.copyToList(posts, PostDTO.class));
        return loginUser;
    }

    /**
     * 记录登录信息
     *
     * @param userId 用户ID
     */
    public void recordLoginInfo(Long userId, String ip) {
        SysUser sysUser = new SysUser();
        sysUser.setUserId(userId);
        sysUser.setLoginIp(ip);
        sysUser.setLoginDate(DateUtils.getNowDate());
        sysUser.setUpdateBy(userId);
        DataPermissionHelper.ignore(() -> userMapper.updateById(sysUser));
    }

    /**
     * 登录校验
     */
    public void checkLogin(LoginType loginType, String tenantId, String username, Supplier<Boolean> supplier) {
        String errorKey = CacheConstants.PWD_ERR_CNT_KEY + username;
        String loginFail = Constants.LOGIN_FAIL;

        // 获取用户登录错误次数，默认为0 (可自定义限制策略 例如: key + username + ip)
        int errorNumber = ObjectUtil.defaultIfNull(RedisUtils.getCacheObject(errorKey), 0);
        // 锁定时间内登录 则踢出
        if (errorNumber >= maxRetryCount) {
            recordLogininfor(tenantId, username, loginFail, MessageUtils.message(loginType.getRetryLimitExceed(), maxRetryCount, lockTime));
            throw new UserException(loginType.getRetryLimitExceed(), maxRetryCount, lockTime);
        }

        if (supplier.get()) {
            // 错误次数递增
            errorNumber++;
            RedisUtils.setCacheObject(errorKey, errorNumber, Duration.ofMinutes(lockTime));
            // 达到规定错误次数 则锁定登录
            if (errorNumber >= maxRetryCount) {
                recordLogininfor(tenantId, username, loginFail, MessageUtils.message(loginType.getRetryLimitExceed(), maxRetryCount, lockTime));
                throw new UserException(loginType.getRetryLimitExceed(), maxRetryCount, lockTime);
            } else {
                // 未达到规定错误次数
                recordLogininfor(tenantId, username, loginFail, MessageUtils.message(loginType.getRetryLimitCount(), errorNumber));
                throw new UserException(loginType.getRetryLimitCount(), errorNumber);
            }
        }

        // 登录成功 清空错误次数
        RedisUtils.deleteObject(errorKey);
    }

    /**
     * 校验租户
     *
     * @param tenantId 租户ID
     */
    public void checkTenant(String tenantId) {
        if (!TenantHelper.isEnable()) {
            return;
        }
        if (StringUtils.isBlank(tenantId)) {
            throw new TenantException("tenant.number.not.blank");
        }
        if (TenantConstants.DEFAULT_TENANT_ID.equals(tenantId)) {
            return;
        }
        SysTenantVo tenant = tenantService.queryByTenantId(tenantId);
        if (ObjectUtil.isNull(tenant)) {
            log.info("登录租户：{} 不存在.", tenantId);
            throw new TenantException("tenant.not.exists");
        } else if (SystemConstants.DISABLE.equals(tenant.getStatus())) {
            log.info("登录租户：{} 已被停用.", tenantId);
            throw new TenantException("tenant.blocked");
        } else if (ObjectUtil.isNotNull(tenant.getExpireTime())
            && new Date().after(tenant.getExpireTime())) {
            log.info("登录租户：{} 已超过有效期.", tenantId);
            throw new TenantException("tenant.expired");
        }
    }

    /**
     * 小程序微信登录
     * @param xcxCode 小程序调用 wx.login 获取的 code
     * @param reqTenantId 接口请求的租户ID（可选）
     * @param client 客户端配置对象
     * @return 登录结果
     */
    public LoginVo xcxLogin(String xcxCode, String reqTenantId, SysClientVo client) {
        if (StringUtils.isBlank(xcxAppid) || StringUtils.isBlank(xcxSecret)) {
            throw new ServiceException("微信小程序登录未配置appid或secret，请在后端 application.yml 中配置 wechat.xcx 项");
        }
        log.info("--- [微信登录校验] 当前调用微信接口加载的配置 AppID: [{}], Code: [{}] ---", xcxAppid, xcxCode);
        // 直接调用微信 code2session 接口，一次性获取 openid 与 session_key
        // （JustAuth 的 AuthToken 不返回 session_key，而虚拟支付签名必须用到它）
        String sessionUrl = String.format(
            "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
            xcxAppid, xcxSecret, xcxCode);
        String sessionResp = HttpUtil.get(sessionUrl);
        JSONObject sessionObj = JSONUtil.parseObj(sessionResp);
        String openid = sessionObj.getStr("openid");
        String sessionKey = sessionObj.getStr("session_key");
        if (StrUtil.isBlank(openid)) {
            log.error("微信登录凭证校验失败: {}", sessionResp);
            throw new ServiceException("微信登录凭证校验失败: " + sessionObj.getStr("errmsg"));
        }
        
        // 1. 计算应注册/绑定的租户（公司）
        String tenantId = StringUtils.defaultIfBlank(reqTenantId, xcxTenantId);
        if (StringUtils.isBlank(tenantId)) {
            tenantId = TenantConstants.DEFAULT_TENANT_ID;
        }

        // 2. 通过 openid 查询用户 (在租户上下文中查询)
        String finalTenantId = tenantId;
        SysUserVo user = TenantHelper.dynamic(finalTenantId, () -> userService.selectUserByOpenId(openid));
        
        // 3. 如果不存在，先判断是否已注销，再决定是否自动注册
        if (ObjectUtil.isNull(user)) {
            // 已注销账号（del_flag 非 '0'）再次登录时，openid 仍对应一条软删记录，
            // 此处查全量（含已删）以识别注销态，避免被当成新用户自动注册
            boolean cancelled = TenantHelper.dynamic(finalTenantId, () -> userService.existsCancelledByOpenId(openid));
            if (cancelled) {
                throw new ServiceException("该账号已注销");
            }
            user = TenantHelper.dynamic(finalTenantId, () -> {
                // 查找“小程序用户”部门
                SysDeptBo deptBo = new SysDeptBo();
                deptBo.setDeptName("小程序用户");
                List<SysDeptVo> depts = DataPermissionHelper.ignore(() -> deptService.selectDeptList(deptBo));
                Long deptId = null;
                if (CollUtil.isNotEmpty(depts)) {
                    deptId = depts.get(0).getDeptId();
                } else {
                    log.warn("租户 {} 下未找到名称为 '小程序用户' 的部门，微信小程序新注册用户 deptId 将设为 null", finalTenantId);
                }
                
                SysUserBo userBo = new SysUserBo();
                // 避免用户名冲突，用户名使用 wx_ + 雪花 ID 保证唯一，防止超出数据库 30 字符长度限制
                userBo.setUserName("wx_" + IdUtil.getSnowflakeNextId());
                userBo.setOpenId(openid);
                userBo.setNickName("微信用户");
                userBo.setStatus(SystemConstants.NORMAL);
                userBo.setUserType(UserType.APP_USER.getUserType());
                userBo.setDeptId(deptId);
                // 自动生成随机加密密码
                userBo.setPassword(BCrypt.hashpw(IdUtil.fastSimpleUUID()));
                
                boolean regSuccess = userService.registerUser(userBo, finalTenantId);
                if (!regSuccess) {
                    throw new ServiceException("微信用户自动注册失败");
                }
                
                return userService.selectUserByOpenId(openid);
            });
            
            if (ObjectUtil.isNull(user)) {
                throw new ServiceException("获取新注册微信用户失败");
            }
        } else if (SystemConstants.DISABLE.equals(user.getStatus())) {
            throw new ServiceException("您的微信账号已被停用，请联系管理员！");
        }
        
        // 4. 构建 LoginUser 并生成 token
        SysUserVo finalUser = user;

        // 保存 session_key 到 Redis，供小程序虚拟支付签名使用（微信 session_key 有效期约 3 天）
        if (StringUtils.isNotBlank(sessionKey)) {
            RedisUtils.setCacheObject(ISysPointsService.SESSION_KEY_CACHE + finalUser.getUserId(),
                sessionKey, Duration.ofDays(3));
        }

        LoginUser loginUser = TenantHelper.dynamic(finalUser.getTenantId(), () -> {
            return buildLoginUser(finalUser);
        });
        
        loginUser.setClientKey(client.getClientKey());
        loginUser.setDeviceType(client.getDeviceType());
        
        SaLoginParameter model = new SaLoginParameter();
        model.setDeviceType(client.getDeviceType());
        model.setTimeout(client.getTimeout());
        model.setActiveTimeout(client.getActiveTimeout());
        model.setExtra(LoginHelper.CLIENT_KEY, client.getClientId());
        
        // 生成token
        LoginHelper.login(loginUser, model);
        
        // 记录登录日志与登录信息
        recordLogininfor(finalUser.getTenantId(), finalUser.getUserName(), Constants.LOGIN_SUCCESS, MessageUtils.message("user.login.success"));
        recordLoginInfo(finalUser.getUserId(), ServletUtils.getClientIP());
        
        LoginVo loginVo = new LoginVo();
        loginVo.setAccessToken(StpUtil.getTokenValue());
        loginVo.setExpireIn(StpUtil.getTokenTimeout());
        loginVo.setClientId(client.getClientId());
        loginVo.setOpenid(openid);
        return loginVo;
    }


}
