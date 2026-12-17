package com.example.todo;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 内存实现，仅用于演示。后续换成数据库时，只需要替换这一层，Resource 和模板不用动。
 */
@ApplicationScoped
public class TodoService {

    public static final String ALL = "all";
    public static final String ACTIVE = "active";
    public static final String DONE = "done";

    private final AtomicLong seq = new AtomicLong();
    private final Map<Long, Todo> store = new ConcurrentSkipListMap<>();

    public TodoService() {
        add("体验 Quarkus 4 + htmx + daisyUI");
        add("双击标题可以编辑（Alpine.js）");
    }

    public static String normalizeFilter(String filter) {
        return ACTIVE.equals(filter) || DONE.equals(filter) ? filter : ALL;
    }

    public List<Todo> list(String filter) {
        return switch (normalizeFilter(filter)) {
            case ACTIVE -> store.values().stream().filter(t -> !t.done()).toList();
            case DONE -> store.values().stream().filter(Todo::done).toList();
            default -> List.copyOf(store.values());
        };
    }

    public long remaining() {
        return store.values().stream().filter(t -> !t.done()).count();
    }

    public void add(String title) {
        String clean = clean(title);
        if (clean.isEmpty()) {
            return;
        }
        long id = seq.incrementAndGet();
        store.put(id, new Todo(id, clean, false));
    }

    public void toggle(long id) {
        store.computeIfPresent(id, (k, t) -> t.withDone(!t.done()));
    }

    public void rename(long id, String title) {
        String clean = clean(title);
        if (clean.isEmpty()) {
            return;
        }
        store.computeIfPresent(id, (k, t) -> t.withTitle(clean));
    }

    public void delete(long id) {
        store.remove(id);
    }

    public void clearDone() {
        store.values().removeIf(Todo::done);
    }

    private static String clean(String title) {
        if (title == null) {
            return "";
        }
        String t = title.strip();
        return t.length() > 200 ? t.substring(0, 200) : t;
    }
}
