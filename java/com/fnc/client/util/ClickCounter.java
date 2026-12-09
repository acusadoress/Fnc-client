package com.fnc.client.util;

import java.util.ArrayDeque;

/** Conta cliques por segundo (CPS). */
public final class ClickCounter {
    private final ArrayDeque<Long> clicks = new ArrayDeque<Long>();

    public synchronized void click() {
        clicks.addLast(System.currentTimeMillis());
        // Limite de seguranca para nao crescer sem fim
        while (clicks.size() > 100) clicks.pollFirst();
    }

    public synchronized int getCps() {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) clicks.pollFirst();
        return clicks.size();
    }
}
