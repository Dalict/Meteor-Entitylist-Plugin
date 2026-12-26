package com.dalict.entitylist;

import com.dalict.entitylist.hud.EntityListHud;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.hud.Hud;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EntityListAddon extends MeteorAddon {
    public static final String NAME = "Entity List";
    public static final Logger LOG = LoggerFactory.getLogger("entity-list");

    @Override
    public void onInitialize() {
        LOG.info("Initializing {}", NAME);

        // Systems.init() runs before addon initialisation, so Hud is available here.
        Hud.get().register(EntityListHud.INFO);
    }

    @Override
    public String getPackage() {
        return "com.dalict.entitylist";
    }
}
