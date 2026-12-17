package com.example.todo;

public record Todo(long id, String title, boolean done) {

    public Todo withDone(boolean done) {
        return new Todo(id, title, done);
    }

    public Todo withTitle(String title) {
        return new Todo(id, title, done);
    }
}
