package cn.ayeez.blogserver.controller.user;

import cn.ayeez.blogcommon.util.Result;
import cn.ayeez.blogpojo.dto.response.SiteVisitStats;
import cn.ayeez.blogserver.service.postServer.SiteStatsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/post/stats")
@RequiredArgsConstructor
public class SiteStatsController {

    private final SiteStatsService siteStatsService;

    /**
     * 记录一次页面访问。
     * <p>
     * 优先使用请求头中的访客标识；若缺失则使用 IP + UA 兜底生成。
     *
     * @param visitorKey 前端传入的访客唯一标识
     * @param path       当前访问路径
     * @param request    HTTP 请求对象
     * @return 统一返回结果
     */
    @PostMapping("/track")
    public ResponseEntity<Result<Void>> trackVisit(
            @RequestHeader(value = "X-Visitor-Key", required = false) String visitorKey,
            @RequestParam(value = "path", required = false, defaultValue = "/") String path,
            HttpServletRequest request) {
        // 客户端地址由 Tomcat 从可信代理解析，避免直接使用客户端提供的转发头。
        String clientIp = request.getRemoteAddr();
        String userAgent = request.getHeader("User-Agent");
        if ((visitorKey != null && visitorKey.length() > 128)
                || path.length() > 255 || (userAgent != null && userAgent.length() > 512)) {
            return ResponseEntity.badRequest().body(Result.error(400, "访问统计参数过长"));
        }
        if (!StringUtils.hasText(visitorKey)) {
            // 将 IP 和 UA 压缩成定长访客标识，避免超过数据库列宽。
            visitorKey = "fallback-" + DigestUtils.md5DigestAsHex(
                    (clientIp + "|" + userAgent).getBytes(StandardCharsets.UTF_8));
        }
        siteStatsService.trackVisit(visitorKey, clientIp, userAgent, path);
        return ResponseEntity.ok(Result.success());
    }

    /**
     * 获取站点访问统计信息。
     *
     * @return 包含浏览量与访客数的统计结果
     */
    @GetMapping
    public Result<SiteVisitStats> stats() {
        return Result.success(siteStatsService.getStats());
    }

}
