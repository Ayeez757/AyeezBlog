package cn.ayeez.blogserver.controller.admin;

import cn.ayeez.blogcommon.util.Result;
import cn.ayeez.blogcommon.util.LoginAttemptGuard;
import cn.ayeez.blogpojo.bo.Auth;
import cn.ayeez.blogpojo.dto.response.LoginInfo;
import cn.ayeez.blogserver.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;

/**
 * 后台认证相关接口。
 */
@Slf4j
@RestController
@RequestMapping("/admin")
public class AdminAuthController {

    @Autowired
    private AuthService authServer;

    private final LoginAttemptGuard attempts = new LoginAttemptGuard(Clock.systemUTC());

    /**
     * 管理员登录接口。
     *
     * @param auth 登录参数（账号、密码）
     * @return 登录成功返回用户信息与 token，失败返回错误信息
     */
    @PostMapping("/login")
    public Result<?> login(@RequestBody Auth auth, HttpServletRequest request, HttpServletResponse response) {
        String username = auth == null ? null : auth.getUsername();
        if (username == null || username.isBlank() || username.length() > 128) {
            return Result.error(400, "账号密码错误");
        }

        String source = request.getRemoteAddr();
        long retry = attempts.reserve(source, username);
        if (retry > 0) {
            response.setStatus(429);
            response.setHeader("Retry-After", Long.toString(retry));
            log.warn("管理员登录限流，来源：{}", source);
            return Result.error(429, "登录尝试过多，请 " + retry + " 秒后再试");
        }

        LoginInfo loginInfo = authServer.login(auth);
        if (loginInfo == null) {
            log.info("管理员登录失败，来源：{}", source);
            return Result.error(403, "账号密码错误");
        }
        log.info("管理员登录成功，账号 ID：{}，来源：{}", loginInfo.getId(), source);
        return Result.success(loginInfo);
    }

    /**
     * 管理员登出接口：吊销当前 token。
     */
    @PostMapping("/logout")
    public Result logout(HttpServletRequest request) {
        String token = request.getHeader("token");
        if (token == null || token.isBlank()) {
            return Result.error(401, "未登录");
        }
        boolean revoked = authServer.logout(token);
        if (!revoked) {
            return Result.error(400, "登出失败");
        }
        return Result.success("登出成功");
    }

}
