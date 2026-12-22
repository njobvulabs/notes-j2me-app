import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordEnumeration;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.util.Vector;

public class NotesStore {
    private static final String RS = "notes_db";

    public Vector loadNotes() {
        Vector notes = new Vector();
        RecordStore rs = null;
        RecordEnumeration en = null;
        try {
            rs = RecordStore.openRecordStore(RS, true);
            if (rs.getNumRecords() == 0) {
                return notes;
            }
            en = rs.enumerateRecords(null, null, false);
            if (en.hasNextElement()) {
                int recId = en.nextRecordId();
                byte[] data = rs.getRecord(recId);
                DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data));
                try {
                    int count = dis.readInt();
                    for (int i = 0; i < count; i++) {
                        Note n = new Note();
                        n.id = dis.readUTF();
                        n.title = dis.readUTF();
                        n.body = dis.readUTF();
                        n.createdAt = dis.readLong();
                        n.updatedAt = dis.readLong();
                        n.pinned = dis.readBoolean();
                        notes.addElement(n);
                    }
                } catch (Exception e) {
                    // if corrupt, return what we got
                } finally {
                    try { dis.close(); } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            // return empty
        } finally {
            if (en != null) try { en.destroy(); } catch (Exception ignored) {}
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
        return notes;
    }

    public void saveNotes(Vector notes) {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RS, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            int count = notes == null ? 0 : notes.size();
            dos.writeInt(count);
            for (int i = 0; i < count; i++) {
                Note n = (Note) notes.elementAt(i);
                dos.writeUTF(n.id == null ? "" : n.id);
                dos.writeUTF(n.title == null ? "" : n.title);
                dos.writeUTF(n.body == null ? "" : n.body);
                dos.writeLong(n.createdAt);
                dos.writeLong(n.updatedAt);
                dos.writeBoolean(n.pinned);
            }
            dos.flush();
            byte[] data = baos.toByteArray();
            try { dos.close(); } catch (Exception ignored) {}
            try { baos.close(); } catch (Exception ignored) {}

            RecordEnumeration en = rs.enumerateRecords(null, null, false);
            if (en.hasNextElement()) {
                int recId = en.nextRecordId();
                rs.setRecord(recId, data, 0, data.length);
                while (en.hasNextElement()) {
                    int extra = en.nextRecordId();
                    try { rs.deleteRecord(extra); } catch (Exception ignored) {}
                }
            } else {
                rs.addRecord(data, 0, data.length);
            }
            try { en.destroy(); } catch (Exception ignored) {}
        } catch (Exception e) {
            // ignore
        } finally {
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
    }
}
