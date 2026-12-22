import javax.microedition.lcdui.Font;

public class UiFont {
    public static Font get(int faceSetting, int sizeSetting, int style) {
        int face = Font.FACE_SYSTEM;
        if (faceSetting == SettingsStore.FACE_PROPORTIONAL) face = Font.FACE_PROPORTIONAL;
        else if (faceSetting == SettingsStore.FACE_MONOSPACE) face = Font.FACE_MONOSPACE;

        int size = (sizeSetting == SettingsStore.FONT_SMALL) ? Font.SIZE_SMALL : Font.SIZE_MEDIUM;
        return Font.getFont(face, style, size);
    }

    public static String sizeName(int sizeSetting) {
        return sizeSetting == SettingsStore.FONT_SMALL ? "Small" : "Medium";
    }

    public static String faceName(int faceSetting) {
        if (faceSetting == SettingsStore.FACE_PROPORTIONAL) return "Proportional";
        if (faceSetting == SettingsStore.FACE_MONOSPACE) return "Monospace";
        return "System";
    }
}
