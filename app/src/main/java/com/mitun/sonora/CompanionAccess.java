package com.mitun.sonora;

import android.app.Activity;

/** No worker, timer or listener. The visible Activity owns the opt-in session. */
public final class CompanionAccess {
    private static CompanionSession session;

    public static synchronized void enable(Activity activity) {
        if(session==null) session=new CompanionSession();
        session.enable(activity);
    }
    public static synchronized void visible(Activity activity) {
        if(session!=null) session.visible(activity);
    }
    public static synchronized void stopped(Activity activity) {
        if(session!=null) session.stop(activity,activity.isChangingConfigurations());
    }
    public static synchronized void disable() { if(session!=null) session.disable(); }
    public static synchronized Activity owner() {
        Activity activity=session==null?null:(Activity)session.owner();
        return activity != null && !activity.isFinishing() && !activity.isDestroyed() ? activity : null;
    }
    static synchronized long generation() { return session==null?0:session.generation(); }
    private CompanionAccess() {}
}
