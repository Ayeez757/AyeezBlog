package cn.ayeez.blogcommon.util;

import java.util.UUID;


public class AbbrlinkUtil {
    public static String getShortUrl() {
        // 保持六位十六进制格式，重复值由数据库主键拦截。
        return UUID.randomUUID().toString().substring(0, 6);
    }


}
