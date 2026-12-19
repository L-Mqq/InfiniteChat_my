package org.mycode.realtimeservice.utils;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;


@Component
public class SnowflakeDynamicUtil {

    private static Snowflake snowflake;

    public SnowflakeDynamicUtil(@Value("${snowflake.workerId}") long workerId,
                                @Value("${snowflake.datacenterId}") long dataCenterId) {
        snowflake = IdUtil.getSnowflake(workerId, dataCenterId);
    }

    public static long nextId() {
        return snowflake.nextId();
    }
}