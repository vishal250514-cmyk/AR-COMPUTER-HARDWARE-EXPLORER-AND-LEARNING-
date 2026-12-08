package com.arcomputer.ui.modules;

/**
 * Lifecycle interface for workspace modules hosted inside MainFrame.
 */
public interface ModulePanel {
    default void onShow() {}
    default void onHide() {}
}
