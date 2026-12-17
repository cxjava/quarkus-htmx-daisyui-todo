package com.example.todo;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestForm;

import java.util.List;

/**
 * 约定：
 *  - 页面 GET / 返回整页；带 HX-Request 头时只返回 section 片段（同一个模板里的 fragment）。
 *  - 所有写操作（POST/PUT/DELETE）都返回 section 片段，由 htmx 整块替换 #todo-section。
 *  - 业务逻辑在 TodoService，这里只做请求 -> 渲染的适配。
 */
@Path("/")
@Produces(MediaType.TEXT_HTML)
public class TodoResource {

    @CheckedTemplate
    static class Templates {
        // templates/TodoResource/index.html（整页）
        static native TemplateInstance index(List<Todo> todos, String filter, long remaining);

        // templates/TodoResource/index.html 里的 {#fragment id=section}
        static native TemplateInstance index$section(List<Todo> todos, String filter, long remaining);
    }

    @Inject
    TodoService service;

    @GET
    public TemplateInstance index(
            @QueryParam("filter") @DefaultValue("all") String filter,
            @HeaderParam("HX-Request") String hxRequest,
            @HeaderParam("HX-History-Restore-Request") String historyRestore) {
        // 浏览器后退/刷新历史时需要完整页面，不能只返回片段
        boolean partial = "true".equals(hxRequest) && !"true".equals(historyRestore);
        return partial ? section(filter) : page(filter);
    }

    @POST
    @Path("/todos")
    public TemplateInstance create(@QueryParam("filter") @DefaultValue("all") String filter,
                                   @RestForm String title) {
        service.add(title);
        return section(filter);
    }

    @POST
    @Path("/todos/{id}/toggle")
    public TemplateInstance toggle(long id, @QueryParam("filter") @DefaultValue("all") String filter) {
        service.toggle(id);
        return section(filter);
    }

    @PUT
    @Path("/todos/{id}")
    public TemplateInstance rename(long id, @QueryParam("filter") @DefaultValue("all") String filter,
                                   @RestForm String title) {
        service.rename(id, title);
        return section(filter);
    }

    @DELETE
    @Path("/todos/completed")
    public TemplateInstance clearDone(@QueryParam("filter") @DefaultValue("all") String filter) {
        service.clearDone();
        return section(filter);
    }

    @DELETE
    @Path("/todos/{id}")
    public TemplateInstance delete(long id, @QueryParam("filter") @DefaultValue("all") String filter) {
        service.delete(id);
        return section(filter);
    }

    private TemplateInstance page(String filter) {
        String f = TodoService.normalizeFilter(filter);
        return Templates.index(service.list(f), f, service.remaining());
    }

    private TemplateInstance section(String filter) {
        String f = TodoService.normalizeFilter(filter);
        return Templates.index$section(service.list(f), f, service.remaining());
    }
}
