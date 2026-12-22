import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import java.util.Vector;

public class NotesMidlet extends MIDlet {
    private Display display;
    private SettingsStore settings;
    private NotesStore notesStore;
    private Vector notes;

    private NotesListCanvas listCanvas;
    private NoteViewCanvas viewCanvas;
    private SettingsCanvas settingsCanvas;
    private AboutCanvas aboutCanvas;
    private EditNoteCanvas editCanvas;

    public NotesMidlet() {
        display = Display.getDisplay(this);
        settings = new SettingsStore();
        notesStore = new NotesStore();
        notes = new Vector();
    }

    protected void startApp() {
        if (listCanvas == null) {
            settings.load();
            notes = notesStore.loadNotes();
            ensureSeedIfEmpty();
            listCanvas = new NotesListCanvas(this);
            viewCanvas = new NoteViewCanvas(this);
            settingsCanvas = new SettingsCanvas(this);
            aboutCanvas = new AboutCanvas(this);
            editCanvas = new EditNoteCanvas(this);
            restoreLastScreen();
        } else {
            // resume
            showList();
        }
    }

    protected void pauseApp() {
        saveAll();
    }

    protected void destroyApp(boolean unconditional) {
        saveAll();
    }

    public Display getDisplay() {
        return display;
    }

    public SettingsStore getSettings() {
        return settings;
    }

    public Vector getNotes() {
        return notes;
    }

    public Theme getTheme() {
        return Theme.forId(settings.theme);
    }

    public void saveAll() {
        notesStore.saveNotes(notes);
        settings.save();
    }

    private void ensureSeedIfEmpty() {
        if (notes.size() == 0) {
            Note n = new Note();
            n.id = makeId();
            n.title = "Welcome";
            n.body = "This is your Notes app.\n\nUse the left key for the menu to create, edit, search, and change settings.";
            n.createdAt = System.currentTimeMillis();
            n.updatedAt = n.createdAt;
            n.pinned = true;
            notes.addElement(n);
            saveAll();
        }
    }

    public String makeId() {
        return String.valueOf(System.currentTimeMillis()) + "-" + String.valueOf(notes.size()) + "-" + String.valueOf((int)(System.currentTimeMillis() & 0xFFFF));
    }

    public void showList() {
        settings.lastScreen = "list";
        settings.lastNoteId = "";
        settings.save();
        listCanvas.refresh();
        display.setCurrent(listCanvas);
    }

    public void showNote(Note n) {
        if (n == null) { showList(); return; }
        settings.lastScreen = "view";
        settings.lastNoteId = n.id;
        settings.save();
        viewCanvas.setNote(n);
        display.setCurrent(viewCanvas);
    }

    public void showSettings() {
        settingsCanvas.refresh();
        display.setCurrent(settingsCanvas);
    }

    public void showAbout() {
        aboutCanvas.refresh();
        display.setCurrent(aboutCanvas);
    }

    public void showAlert(String title, String msg) {
        Alert a = new Alert(title, msg, null, AlertType.INFO);
        a.setTimeout(1500);
        display.setCurrent(a, display.getCurrent());
    }

    public void startNewNote() {
        Note n = new Note();
        n.id = makeId();
        n.createdAt = System.currentTimeMillis();
        n.updatedAt = n.createdAt;
        editCanvas.begin(n, true);
        display.setCurrent(editCanvas);
    }

    public void startEditNote(Note n) {
        if (n == null) return;
        editCanvas.begin(n, false);
        display.setCurrent(editCanvas);
    }

    public void deleteNote(Note n) {
        if (n == null) return;
        for (int i = 0; i < notes.size(); i++) {
            if (n == notes.elementAt(i) || (n.id != null && n.id.equals(((Note)notes.elementAt(i)).id))) {
                notes.removeElementAt(i);
                break;
            }
        }
        saveAll();
        showList();
    }

    public void togglePin(Note n) {
        if (n == null) return;
        n.pinned = !n.pinned;
        n.updatedAt = System.currentTimeMillis();
        saveAll();
    }

    public void sortNotes(Vector src, Vector out) {
        out.removeAllElements();
        // copy
        for (int i = 0; i < src.size(); i++) out.addElement(src.elementAt(i));
        // simple insertion sort: pinned first, then sort mode
        for (int i = 1; i < out.size(); i++) {
            Note a = (Note) out.elementAt(i);
            int j = i - 1;
            while (j >= 0 && shouldComeBefore(a, (Note) out.elementAt(j))) {
                out.setElementAt(out.elementAt(j), j + 1);
                j--;
            }
            out.setElementAt(a, j + 1);
        }
    }

    private boolean shouldComeBefore(Note a, Note b) {
        if (a.pinned != b.pinned) return a.pinned; // pinned first
        switch (settings.sortMode) {
            case SettingsStore.SORT_TITLE:
                String ta = a.safeTitle().toLowerCase();
                String tb = b.safeTitle().toLowerCase();
                int cmp = ta.compareTo(tb);
                if (cmp != 0) return cmp < 0;
                return a.updatedAt > b.updatedAt;
            case SettingsStore.SORT_OLDEST:
                if (a.updatedAt != b.updatedAt) return a.updatedAt < b.updatedAt;
                return a.safeTitle().toLowerCase().compareTo(b.safeTitle().toLowerCase()) < 0;
            default: // SORT_UPDATED
                if (a.updatedAt != b.updatedAt) return a.updatedAt > b.updatedAt;
                return a.safeTitle().toLowerCase().compareTo(b.safeTitle().toLowerCase()) < 0;
        }
    }

    public Note findNoteById(String id) {
        if (id == null) return null;
        for (int i = 0; i < notes.size(); i++) {
            Note n = (Note) notes.elementAt(i);
            if (id.equals(n.id)) return n;
        }
        return null;
    }

    private void restoreLastScreen() {
        String screen = settings.lastScreen;
        String lastId = settings.lastNoteId;
        if ("view".equals(screen) && lastId != null && lastId.length() > 0) {
            Note n = findNoteById(lastId);
            if (n != null) {
                showNote(n);
                return;
            }
        }
        showList();
    }

    public void exitApp() {
        saveAll();
        destroyApp(false);
        notifyDestroyed();
    }
}
