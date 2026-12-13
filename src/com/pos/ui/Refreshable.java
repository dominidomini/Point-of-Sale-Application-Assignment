package com.pos.ui;

/** A screen that can reload its data from the database (called when its tab is selected). */
public interface Refreshable {
    void refresh();
}
