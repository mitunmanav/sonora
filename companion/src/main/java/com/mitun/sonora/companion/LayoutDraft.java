package com.mitun.sonora.companion;

import java.util.*;

/** Phone-only preview. Nothing is persisted until explicit Save. */
final class LayoutDraft {
    final List<String> order=new ArrayList<>(), favourites=new ArrayList<>();
    final Set<String> hidden=new LinkedHashSet<>();
    LayoutDraft(Collection<String> installed,String orderText,String favouritesText,Collection<String> hiddenApps) {
        addUnique(order,Arrays.asList(orderText.split("\n"))); addUnique(order,installed);
        addUnique(favourites,Arrays.asList(favouritesText.split("\n"))); hidden.addAll(hiddenApps);
    }
    List<String> rows() {
        List<String> rows=new ArrayList<>();
        for(String pkg:favourites) if(order.contains(pkg)) rows.add(pkg);
        for(String pkg:order) if(!rows.contains(pkg)) rows.add(pkg);
        return rows;
    }
    void move(String pkg,int direction) {
        if(direction!=-1 && direction!=1) throw new IllegalArgumentException("Invalid move");
        List<String> group=new ArrayList<>(); boolean pinned=favourites.contains(pkg);
        for(String name:rows()) if(favourites.contains(name)==pinned) group.add(name);
        int from=group.indexOf(pkg),to=from+direction;
        if(from<0 || to<0 || to>=group.size()) return;
        String neighbour=group.get(to); List<String> target=pinned?favourites:order;
        Collections.swap(target,target.indexOf(pkg),target.indexOf(neighbour));
    }
    void favourite(String pkg) { if(!favourites.remove(pkg)) favourites.add(pkg); }
    void hide(String pkg) { if(!hidden.remove(pkg)) hidden.add(pkg); }
    static String lines(Collection<String> values) {
        StringBuilder out=new StringBuilder(); for(String value:values) { if(out.length()>0) out.append('\n'); out.append(value); } return out.toString();
    }
    private static void addUnique(List<String> target,Collection<String> source) {
        for(String name:source) if(!name.trim().isEmpty() && !target.contains(name.trim())) target.add(Commands.packageName(name.trim()));
    }
}
