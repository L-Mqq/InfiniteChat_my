package org.mycode.userservice.utils;

import cn.hutool.core.util.StrUtil;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import jakarta.annotation.Resource;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import io.minio.http.Method;

import java.util.concurrent.TimeUnit;

@Service
public class OssUtils {

    @Resource
    private MinioClient minioClient;

    @Value("${minio.url}")
    private String url;

    @SneakyThrows
    public String uploadUrl(String bucketName, String objectName, Integer expires) {
        //生成一个有时间限制的预签名 URL
        //客户端拿到 URL 后，可以在有效期内用 HTTP PUT 请求将文件上传到指定位置。
        return minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                        .method(Method.PUT)
                        .bucket(bucketName)
                        .object(objectName)
                        .expiry(expires, TimeUnit.SECONDS)
                        .build());
    }

    /*这个方法只是拼接字符串，不会检查文件是否存在，也不会自动生成带权限的下载链接。
    如果桶是私有的，直接访问该地址可能被拒绝；
    如果客户端不在 MinIO 所在机器上，localhost 也需要换成客户端能访问的地址。*/
    public String downUrl(String bucketName, String fileName) {
        return url + StrUtil.SLASH + bucketName + StrUtil.SLASH + fileName;
    }
}
