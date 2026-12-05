package com.bms.betterhome.gui;

import java.util.UUID;

public record MenuAction(Type type, UUID homeId, int page) {
    public enum Type { TELEPORT, DELETE, ADD, PREVIOUS, NEXT, PURCHASE, CONFIRM_DELETE, CANCEL, EDIT_CURRENT, EDIT_COORDINATES, EDIT_SAVE }

    public static MenuAction simple(Type type, int page) {
        return new MenuAction(type, null, page);
    }

    public static MenuAction home(Type type, UUID homeId, int page) {
        return new MenuAction(type, homeId, page);
    }
}
