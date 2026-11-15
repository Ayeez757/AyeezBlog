package cn.ayeez.blogserver;

import cn.ayeez.blogserver.controller.user.SiteStatsController;
import cn.ayeez.blogserver.service.postServer.SiteStatsService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SiteStatsControllerTest {

    @Test
    void validatesColumnWidthsAndUsesAStableFallbackKey() {
        var keys = new ArrayList<String>();
        var controller = new SiteStatsController((SiteStatsService) Proxy.newProxyInstance(
                SiteStatsService.class.getClassLoader(), new Class<?>[]{SiteStatsService.class},
                (proxy, method, args) -> {
                    assertEquals("trackVisit", method.getName());
                    assertEquals("192.0.2.10", args[1]);
                    keys.add((String) args[0]);
                    return null;
                }));
        var request = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getRemoteAddr" -> "192.0.2.10";
                    case "getHeader" -> {
                        assertEquals("User-Agent", args[0]);
                        yield "u".repeat(512);
                    }
                    default -> throw new AssertionError(method.getName());
                });

        assertEquals(400, controller.trackVisit("x".repeat(129), "/", request).getStatusCode().value());
        assertEquals(400, controller.trackVisit("demo", "/".repeat(256), request).getStatusCode().value());
        assertTrue(keys.isEmpty());
        assertEquals(200, controller.trackVisit(null, "/", request).getStatusCode().value());
        assertEquals(200, controller.trackVisit(null, "/", request).getStatusCode().value());
        assertTrue(keys.get(0).matches("fallback-[0-9a-f]{32}"));
        assertEquals(List.of(keys.get(0), keys.get(0)), keys);
    }
}
