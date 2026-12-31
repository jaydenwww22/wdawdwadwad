package de.normaltaste;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class NormalTaste implements ClientModInitializer {
    // Solange diese Datei existiert, ist der Normal-Modus AN.
    // Darin stehen deine eigenen Werte, auch nach einem Neustart.
    private final Path sicherung =
            FabricLoader.getInstance().getConfigDir().resolve("normaltaste.properties");

    @Override
    public void onInitializeClient() {
        KeyMapping.Category kategorie = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("normaltaste", "haupt"));
        KeyMapping taste = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.normaltaste.umschalten",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                kategorie));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (taste.consumeClick()) {
                umschalten(client);
            }
        });
    }

    private void umschalten(Minecraft client) {
        try {
            if (Files.exists(sicherung)) {
                zuruecksetzen(client.options);
                melden(client, "Normal-Modus AUS: deine Einstellungen");
            } else {
                normalSetzen(client.options);
                melden(client, "Normal-Modus AN");
            }
            client.options.save();
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            melden(client, "Normal-Taste: Fehler, siehe Log");
        }
    }

    private void normalSetzen(Options o) throws IOException {
        Properties p = new Properties();
        p.setProperty("damageTilt", String.valueOf(o.damageTiltStrength().get()));
        p.setProperty("partikel", o.particles().get().name());
        p.setProperty("helligkeit", String.valueOf(o.gamma().get()));
        // Erst speichern, dann ändern, damit nichts verloren geht.
        try (Writer w = Files.newBufferedWriter(sicherung)) {
            p.store(w, "Eigene Einstellungen");
        }
        o.damageTiltStrength().set(1.0);        // 100 %
        o.particles().set(ParticleStatus.ALL);  // Partikel: Alle
        o.gamma().set(0.5);                     // Helligkeit: 50 %
    }

    private void zuruecksetzen(Options o) throws IOException {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(sicherung)) {
            p.load(r);
        }
        o.damageTiltStrength().set(Double.parseDouble(p.getProperty("damageTilt")));
        o.particles().set(ParticleStatus.valueOf(p.getProperty("partikel")));
        o.gamma().set(Double.parseDouble(p.getProperty("helligkeit")));
        Files.delete(sicherung);
    }

    private void melden(Minecraft client, String text) {
        if (client.player != null) {
            client.player.displayClientMessage(Component.literal(text), true);
        }
    }
}
