package pt.henrique.bettermotds.ping;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class MotdLoader {

    public List<MotdEntry> load(ConfigurationSection section, String path) {
        if (section == null) return Collections.emptyList();

        List<?> raw = section.getList(path);
        if (raw == null || raw.isEmpty()) return Collections.emptyList();

        List<MotdEntry> out = new ArrayList<>();
        for (Object o : raw) {
            String line1 = "";
            String line2 = "";
            String icon = null;

            if (o instanceof ConfigurationSection cs) {
                line1 = cs.getString("line1", "");
                line2 = cs.getString("line2", "");
                icon = cs.getString("icon", null);
            } else if (o instanceof Map<?, ?> map) {
                Object l1 = map.get("line1");
                Object l2 = map.get("line2");
                Object ic = map.get("icon");
                line1 = l1 != null ? String.valueOf(l1) : "";
                line2 = l2 != null ? String.valueOf(l2) : "";
                icon = ic != null ? String.valueOf(ic) : null;
            } else {
                // Unknown structure; skip
                continue;
            }

            out.add(new MotdEntry(line1, line2, icon));
        }
        return out;
    }
}

