/*
 * Decompiled with CFR 0.152.
 */
package com.bms.betterhome.util;

import java.util.LinkedHashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

public final class Text {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private final FileConfiguration config;

    public Text(FileConfiguration config) {
        this.config = config;
    }

    public Component message(String key, Map<String, ?> replacements) {
        return this.component(this.config.getString("messages.prefix", "") + this.config.getString("messages." + key, key), replacements);
    }

    public Component gui(String key, Map<String, ?> replacements) {
        return this.component(this.config.getString("gui-text." + key, key), replacements);
    }

    public Component rawMessage(String key, Map<String, ?> replacements) {
        return this.component(this.config.getString("messages." + key, key), replacements);
    }

    public Component component(String source, Map<String, ?> replacements) {
        String rendered = Text.translateLegacy(source == null ? "" : source);
        TagResolver.Builder resolver = TagResolver.builder();
        for (Map.Entry<String, ?> entry : replacements.entrySet()) {
            resolver.resolver((TagResolver)Placeholder.unparsed((String)entry.getKey(), (String)String.valueOf(entry.getValue())));
        }
        try {
            return MINI_MESSAGE.deserialize(rendered, resolver.build());
        }
        catch (RuntimeException exception) {
            return Component.text((String)rendered);
        }
    }

    public static Map<String, Object> vars(Object ... pairs) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<String, Object>();
        int i = 0;
        while (i + 1 < pairs.length) {
            result.put(String.valueOf(pairs[i]), pairs[i + 1]);
            i += 2;
        }
        return result;
    }

    private static String translateLegacy(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); ++index) {
            if (value.charAt(index) == '&' && index + 1 < value.length()) {
                String tag;
                switch (Character.toLowerCase(value.charAt(index + 1))) {
                    case '0': {
                        String string = "black";
                        break;
                    }
                    case '1': {
                        String string = "dark_blue";
                        break;
                    }
                    case '2': {
                        String string = "dark_green";
                        break;
                    }
                    case '3': {
                        String string = "dark_aqua";
                        break;
                    }
                    case '4': {
                        String string = "dark_red";
                        break;
                    }
                    case '5': {
                        String string = "dark_purple";
                        break;
                    }
                    case '6': {
                        String string = "gold";
                        break;
                    }
                    case '7': {
                        String string = "gray";
                        break;
                    }
                    case '8': {
                        String string = "dark_gray";
                        break;
                    }
                    case '9': {
                        String string = "blue";
                        break;
                    }
                    case 'a': {
                        String string = "green";
                        break;
                    }
                    case 'b': {
                        String string = "aqua";
                        break;
                    }
                    case 'c': {
                        String string = "red";
                        break;
                    }
                    case 'd': {
                        String string = "light_purple";
                        break;
                    }
                    case 'e': {
                        String string = "yellow";
                        break;
                    }
                    case 'f': {
                        String string = "white";
                        break;
                    }
                    case 'k': {
                        String string = "obfuscated";
                        break;
                    }
                    case 'l': {
                        String string = "bold";
                        break;
                    }
                    case 'm': {
                        String string = "strikethrough";
                        break;
                    }
                    case 'n': {
                        String string = "underlined";
                        break;
                    }
                    case 'o': {
                        String string = "italic";
                        break;
                    }
                    case 'r': {
                        String string = "reset";
                        break;
                    }
                    default: {
                        String string = tag = null;
                    }
                }
                if (tag != null) {
                    result.append('<').append(tag).append('>');
                    ++index;
                    continue;
                }
            }
            result.append(value.charAt(index));
        }
        return result.toString();
    }
}

