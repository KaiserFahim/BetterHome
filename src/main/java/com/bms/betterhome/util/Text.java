package com.bms.betterhome.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Map;

public final class Text {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private final FileConfiguration config;

    public Text(FileConfiguration config) {
        this.config = config;
    }

    public Component message(String key, Map<String, ?> replacements) {
        return component(config.getString("messages.prefix", "") + config.getString("messages." + key, key), replacements);
    }

    public Component gui(String key, Map<String, ?> replacements) {
        return component(config.getString("gui-text." + key, key), replacements);
    }

    public Component rawMessage(String key, Map<String, ?> replacements) {
        return component(config.getString("messages." + key, key), replacements);
    }

    public Component component(String source, Map<String, ?> replacements) {
        String rendered = translateLegacy(source == null ? "" : source);
        TagResolver.Builder resolver = TagResolver.builder();
        for (Map.Entry<String, ?> entry : replacements.entrySet()) {
            resolver.resolver(Placeholder.unparsed(entry.getKey(), String.valueOf(entry.getValue())));
        }
        try {
            return MINI_MESSAGE.deserialize(rendered, resolver.build());
        } catch (RuntimeException exception) {
            return Component.text(rendered);
        }
    }

    public static Map<String, Object> vars(Object... pairs) {
        java.util.LinkedHashMap<String, Object> result = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return result;
    }

    private static String translateLegacy(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            if (value.charAt(index) == '&' && index + 1 < value.length()) {
                String tag = switch (Character.toLowerCase(value.charAt(index + 1))) {
                    case '0' -> "black"; case '1' -> "dark_blue"; case '2' -> "dark_green";
                    case '3' -> "dark_aqua"; case '4' -> "dark_red"; case '5' -> "dark_purple";
                    case '6' -> "gold"; case '7' -> "gray"; case '8' -> "dark_gray";
                    case '9' -> "blue"; case 'a' -> "green"; case 'b' -> "aqua";
                    case 'c' -> "red"; case 'd' -> "light_purple"; case 'e' -> "yellow";
                    case 'f' -> "white"; case 'k' -> "obfuscated"; case 'l' -> "bold";
                    case 'm' -> "strikethrough"; case 'n' -> "underlined"; case 'o' -> "italic";
                    case 'r' -> "reset"; default -> null;
                };
                if (tag != null) {
                    result.append('<').append(tag).append('>');
                    index++;
                    continue;
                }
            }
            result.append(value.charAt(index));
        }
        return result.toString();
    }
}
