package org.mycode.offlinedataservice;

import cn.hutool.json.JSONUtil;
import org.mycode.common.model.dto.MessageRequest;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.kafka.annotation.KafkaListener;

@SpringBootApplication(scanBasePackages = {"org.mycode.offlinedataservice", "org.mycode.common"})
@EnableFeignClients(basePackages = "org.mycode.offlinedataservice.client")
public class OfflineDataServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OfflineDataServiceApplication.class, args);
    }

}
