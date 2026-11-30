package com.example.mcai;

import com.example.mcai.command.AiCommand;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AiCompanionMod implements ModInitializer {
    public static final String MOD_ID = "mcai";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        AiCommand.register();
        LOGGER.info("[mcai] AI companion loaded");
    }
}
