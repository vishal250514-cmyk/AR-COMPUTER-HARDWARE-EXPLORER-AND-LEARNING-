package com.arcomputer.ui;

import com.arcomputer.db.HardwareDao;
import com.arcomputer.db.ProgressDao;
import com.arcomputer.db.QuizDao;
import com.arcomputer.model.AppMode;
import com.arcomputer.model.HardwareComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Shared application services, state, and navigation router across all 8 modules.
 */
public class AppContext {
    public final HardwareDao hardwareDao = new HardwareDao();
    public final QuizDao quizDao = new QuizDao();
    public final ProgressDao progressDao = new ProgressDao();

    private final List<HardwareComponent> components;
    private final Map<String, HardwareComponent> componentMap;
    private AppMode appMode = AppMode.BEGINNER;
    private String studentName = "Student";

    private final List<Consumer<AppMode>> modeListeners = new ArrayList<>();
    private NavigationHost navigationHost;

    public interface NavigationHost {
        void navigateTo(String moduleKey);
        void openInExplorer(String componentKey);
        void openInLearningCentre(String componentKey);
    }

    public AppContext() {
        this.components = hardwareDao.getAllComponents();
        this.componentMap = hardwareDao.getComponentMap();
    }

    public void setNavigationHost(NavigationHost host) {
        this.navigationHost = host;
    }

    public List<HardwareComponent> getComponents() { return components; }
    public Map<String, HardwareComponent> getComponentMap() { return componentMap; }
    public HardwareComponent getComponent(String key) { return componentMap.get(key); }

    public AppMode getAppMode() { return appMode; }
    public void setAppMode(AppMode mode) {
        if (this.appMode != mode) {
            this.appMode = mode;
            for (Consumer<AppMode> l : modeListeners) {
                l.accept(mode);
            }
        }
    }

    public void addModeListener(Consumer<AppMode> listener) {
        modeListeners.add(listener);
    }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) {
        if (studentName != null && !studentName.isBlank()) {
            this.studentName = studentName.trim();
        }
    }

    public void navigateTo(String moduleKey) {
        if (navigationHost != null) navigationHost.navigateTo(moduleKey);
    }

    public void openInExplorer(String componentKey) {
        if (navigationHost != null) navigationHost.openInExplorer(componentKey);
    }

    public void openInLearningCentre(String componentKey) {
        if (navigationHost != null) navigationHost.openInLearningCentre(componentKey);
    }
}
