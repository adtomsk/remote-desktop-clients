/*
 * OpaqueAD: предустановленные подключения к узлам Proxmox (#113).
 * Создаются один раз при первом показе списка; паролей нет — их спрашивает приложение при входе.
 * Если пользователь удалил запись, она не возвращается (флаг в generalSettings).
 */
package com.iiordanov.bVNC.ad;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.undatech.opaque.ConnectionSettings;
import com.undatech.remoteClientUi.R;

public final class AdPresets {
    private static final String TAG = "AdPresets";
    private static final String FLAG = "opaquead_presets_v1";
    private static final String[][] PRESETS = {
            // имя, адрес, ВМ (node = консоль самого узла), пользователь
            {"pve9 — узел", "pve9.3dkv.ru", "node", "root@pam"},
            {"pve10 — узел", "pve10.3dkv.ru", "node", "root@pam"},
    };

    private AdPresets() {
    }

    public static void ensure(Context context) {
        try {
            SharedPreferences sp = context.getSharedPreferences("generalSettings", Context.MODE_PRIVATE);
            if (sp.getBoolean(FLAG, false)) return;
            String list = sp.getString("connections", "");
            StringBuilder ids = new StringBuilder(list == null ? "" : list.trim());
            int next = 0;
            java.util.Set<String> existing = new java.util.HashSet<>();
            for (String id : ids.toString().split(" ")) {
                if (id.isEmpty()) continue;
                try {
                    next = Math.max(next, Integer.parseInt(id));
                } catch (NumberFormatException ignored) {
                    // не число — пропускаем
                }
                ConnectionSettings c = new ConnectionSettings(id);
                c.loadFromSharedPreferences(context);
                existing.add(c.getHostname() + "|" + c.getVmname());
            }
            String type = context.getString(R.string.connection_type_pve);
            for (String[] p : PRESETS) {
                if (existing.contains(p[1] + "|" + p[2])) continue;
                String id = Integer.toString(++next);
                ConnectionSettings c = ConnectionSettings.newConnectionFromDefaultTemplate(context, id);
                c.setConnectionTypeString(type);
                c.setNickname(p[0]);
                c.setHostname(p[1]);
                c.setVmname(p[2]);
                c.setUserName(p[3]);
                c.saveToSharedPreferences(context);
                ids.append(ids.length() == 0 ? "" : " ").append(id);
            }
            sp.edit().putString("connections", ids.toString().trim()).putBoolean(FLAG, true).apply();
        } catch (RuntimeException e) {
            Log.e(TAG, "OpaqueAD: presets not created", e);
        }
    }
}
