package com.onecommunity.property.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "wechat.oauth")
public class WechatOAuthProperties {

    private String appId;
    private String appSecret;
    private String redirectUri;
}
