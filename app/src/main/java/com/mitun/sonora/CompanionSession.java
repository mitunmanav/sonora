package com.mitun.sonora;

import java.lang.ref.WeakReference;

/** Foreground ownership independent of Android, so stale publication can be exercised. */
final class CompanionSession {
    private WeakReference<Object> owner;
    private boolean enabled;
    private long generation;
    synchronized void enable(Object value) { enabled=true; owner=new WeakReference<>(value); generation++; }
    synchronized void visible(Object value) { if(enabled) owner=new WeakReference<>(value); }
    synchronized void stop(Object value, boolean recreating) {
        if(owner!=null && owner.get()==value) {
            owner=null; generation++;
            if(!recreating) enabled=false;
        }
    }
    synchronized void disable() { enabled=false; owner=null; generation++; }
    synchronized Object owner() { return enabled && owner!=null?owner.get():null; }
    synchronized long generation() { return generation; }
    synchronized boolean accepts(Object value,long token) { return owner()==value && value!=null && generation==token; }
}
