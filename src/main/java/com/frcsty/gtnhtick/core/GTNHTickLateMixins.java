package com.frcsty.gtnhtick.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

/** Mixins into other mods, loaded only when the mod is present. */
@LateMixin
public class GTNHTickLateMixins implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.gtnhtick.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("appliedenergistics2")) {
            // AE2 grid updates (autocrafting, interfaces, buses)
            mixins.add("ae2.MixinGrid_Freeze");
        }
        if (loadedMods.contains("gregtech")) {
            // GT managed cables and pipes
            mixins.add("gregtech.MixinBaseMetaPipeEntity_Freeze");
        }
        return mixins;
    }
}
