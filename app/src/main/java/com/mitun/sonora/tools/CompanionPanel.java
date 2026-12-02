package com.mitun.sonora.tools;

import com.mitun.sonora.CompanionAccess;
import com.mitun.sonora.ui.SettingRow;
import java.util.ArrayList;
import java.util.List;

/** Explicit opt-in only; authorised ADB carries requests without a LAN listener. */
final class CompanionPanel {
    static void show(ToolActivity host) { host.stack().pushSettings(CompanionPanel.class,"Phone companion",rows(host)); }
    private static List<SettingRow> rows(ToolActivity host) {
        List<SettingRow> rows=new ArrayList<>();
        rows.add(SettingRow.note("Approve your phone in Android debugging first. Allow below gives that authorised connection access to Sonora settings and Search."));
        rows.add(SettingRow.value("Phone access",CompanionAccess.owner()==null?"Off":"Allowed"));
        rows.add(SettingRow.action("Allow phone control",() -> {
            CompanionAccess.enable(host); host.stack().refreshSettings("Phone companion",rows(host));
        }));
        rows.add(SettingRow.action("Stop phone access",() -> {
            CompanionAccess.disable(); host.stack().refreshSettings("Phone companion",rows(host));
        }));
        rows.add(SettingRow.note("Access ends when Sonora is hidden. No network server runs in the launcher. Android debugging has its own permissions and lifetime."));
        return rows;
    }
    private CompanionPanel() {}
}
