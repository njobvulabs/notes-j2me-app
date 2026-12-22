import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;
import javax.microedition.rms.RecordEnumeration;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;

public class SettingsStore {
    public static final int THEME_DAY = 0;
    public static final int THEME_NIGHT = 1;
    public static final int THEME_SEPIA = 2;

    public static final int FONT_SMALL = 0;
    public static final int FONT_MEDIUM = 1;

    public static final int FACE_SYSTEM = 0;
    public static final int FACE_PROPORTIONAL = 1;
    public static final int FACE_MONOSPACE = 2;

    public static final int SORT_UPDATED = 0;
    public static final int SORT_TITLE = 1;
    public static final int SORT_OLDEST = 2;

    private static final String RS = "notes_cfg";

    public int theme = THEME_SEPIA;
    public int fontSize = FONT_SMALL;
    public int fontFace = FACE_PROPORTIONAL;
    public int sortMode = SORT_UPDATED;
    public String lastNoteId = "";
    public String lastScreen = "list"; // list|view|edit

    public void load() {
        RecordStore rs = null;
        RecordEnumeration en = null;
        try {
            rs = RecordStore.openRecordStore(RS, true);
            if (rs.getNumRecords() == 0) {
                save(); // create defaults
                return;
            }
            en = rs.enumerateRecords(null, null, false);
            if (en.hasNextElement()) {
                int id = en.nextRecordId();
                byte[] data = rs.getRecord(id);
                DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data));
                try {
                    theme = clamp(dis.readInt(), 0, 2);
                    fontSize = clamp(dis.readInt(), 0, 1);
                    fontFace = clamp(dis.readInt(), 0, 2);
                    sortMode = clamp(dis.readInt(), 0, 2);
                    lastNoteId = readString(dis);
                    lastScreen = readString(dis);
                    if (lastScreen == null || lastScreen.length() == 0) lastScreen = "list";
                } catch (Exception e) {
                    // keep defaults
                } finally {
                    try { dis.close(); } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            // keep defaults
        } finally {
            if (en != null) try { en.destroy(); } catch (Exception ignored) {}
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
    }

    public void save() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RS, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeInt(theme);
            dos.writeInt(fontSize);
            dos.writeInt(fontFace);
            dos.writeInt(sortMode);
            writeString(dos, lastNoteId);
            writeString(dos, lastScreen);
            dos.flush();
            byte[] data = baos.toByteArray();
            try { dos.close(); } catch (Exception ignored) {}
            try { baos.close(); } catch (Exception ignored) {}

            javax.microedition.rms.RecordEnumeration en = rs.enumerateRecords(null, null, false);
            if (en.hasNextElement()) {
                int id = en.nextRecordId();
                rs.setRecord(id, data, 0, data.length);
                // delete any extras
                while (en.hasNextElement()) {
                    int extra = en.nextRecordId();
                    try { rs.deleteRecord(extra); } catch (Exception ignored) {}
                }
            } else {
                rs.addRecord(data, 0, data.length);
            }
            try { en.destroy(); } catch (Exception ignored) {}
        } catch (Exception e) {
            // ignore save failure on device
        } finally {
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    private static void writeString(DataOutputStream dos, String s) throws Exception {
        if (s == null) s = "";
        dos.writeUTF(s);
    }

    private static String readString(DataInputStream dis) throws Exception {
        return dis.readUTF();
    }
}
