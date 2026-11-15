package cn.ayeez.blogserver.controller.user;

import cn.ayeez.blogcommon.util.Result;
import cn.ayeez.blogserver.runtime.RuntimeConfig;
import cn.ayeez.blogserver.runtime.RuntimeConfigLoader;
import cn.ayeez.blogserver.runtime.RuntimeConfigManager;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * RuntimeConfigDemoController 提供配置热重载演示接口。
 * <p>
 * 该控制器面向 Day1 学习与考核演示：
 * <ul>
 *     <li>查询当前生效配置</li>
 *     <li>通过业务接口观察“配置变化 -> 响应变化”</li>
 * </ul>
 * </p>
 */
@RestController
@RequestMapping("/post/runtime")
public class RuntimeConfigDemoController {

    private final RuntimeConfigManager runtimeConfigManager;

    /**
     * 通过构造器注入运行时配置管理器。
     *
     * @param runtimeConfigManager 运行时配置管理器
     */
    public RuntimeConfigDemoController(RuntimeConfigManager runtimeConfigManager) {
        this.runtimeConfigManager = runtimeConfigManager;
    }

    /**
     * 获取当前生效配置快照。
     *
     * @return 当前配置对象
     */
    @GetMapping("/config")
    public ResponseEntity<Result<RuntimeConfig>> getCurrentConfig() {
        RuntimeConfigLoader.Snapshot snapshot = runtimeConfigManager.getSnapshot();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Runtime-Config-SHA256", snapshot.sha256())
                .body(Result.success(snapshot.config()));
    }

    /**
     * 业务演示接口：返回“推荐卡片”列表。
     * <p>
     * 该接口用于验证热重载是否影响业务行为：
     * <ul>
     *     <li>返回条数由 postPageSize 决定</li>
     *     <li>标题前缀是否带 [STRICT] 由 strictModeEnabled 决定</li>
     * </ul>
     * </p>
     *
     * @return 用于演示业务差异的数据
     */
    @GetMapping("/demo-cards")
    public Result<Map<String, Object>> demoCards() {
        RuntimeConfig runtimeConfig = runtimeConfigManager.getCurrent();
        int size = runtimeConfig.getPostPageSize();
        boolean strictModeEnabled = runtimeConfig.isStrictModeEnabled();

        List<String> cards = new ArrayList<>(size);
        String prefix = strictModeEnabled ? "[STRICT] " : "";
        for (int i = 1; i <= size; i++) {
            cards.add(prefix + "热重载演示卡片 #" + i);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("size", cards.size());
        payload.put("strictModeEnabled", strictModeEnabled);
        payload.put("cards", cards);
        return Result.success(payload);
    }
}
