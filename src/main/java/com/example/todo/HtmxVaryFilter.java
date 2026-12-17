package com.example.todo;

import jakarta.ws.rs.container.ContainerResponseContext;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

/**
 * 同一个 URL 会根据 HX-Request 头返回整页或片段，
 * 加上 Vary 避免浏览器/代理把片段当成整页缓存。
 */
public class HtmxVaryFilter {

    @ServerResponseFilter
    public void addVary(ContainerResponseContext response) {
        response.getHeaders().add("Vary", "HX-Request");
    }
}
