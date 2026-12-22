import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;
import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import java.util.Vector;

public class NotesListCanvas extends BaseCanvas implements CommandListener {
    private Vector filtered;
    private int selected = 0;
    private int scroll = 0;
    private String searchQuery = "";
    private boolean optionsMode = false;
    private String[] options;
    private int optionIndex = 0;

    // inline confirm delete
    private boolean confirmDelete = false;
    private Note pendingDelete = null;

    // search textbox
    private TextBox searchBox;
    private Command searchOk;
    private Command searchCancel;

    public NotesListCanvas(NotesMidlet app) {
        super(app);
        filtered = new Vector();
        options = new String[] {
            "New note",
            "Open",
            "Edit",
            "Delete",
            "Pin/Unpin",
            "Search",
            "Clear search",
            "Sort",
            "Settings",
            "About",
            "Exit"
        };
    }

    public void refresh() {
        rebuildFiltered();
        if (selected >= filtered.size()) selected = filtered.size() - 1;
        if (selected < 0) selected = 0;
        ensureVisible();
        repaint();
    }

    private void rebuildFiltered() {
        Vector all = new Vector();
        app.sortNotes(app.getNotes(), all);
        filtered.removeAllElements();
        String q = searchQuery == null ? "" : searchQuery.trim().toLowerCase();
        for (int i = 0; i < all.size(); i++) {
            Note n = (Note) all.elementAt(i);
            if (q.length() == 0) {
                filtered.addElement(n);
            } else {
                String hay = (n.safeTitle() + " " + (n.body == null ? "" : n.body)).toLowerCase();
                if (hay.indexOf(q) >= 0) filtered.addElement(n);
            }
        }
    }

    protected void paint(Graphics g) {
        width = getWidth();
        height = getHeight();
        Theme t = theme();
        drawBackground(g);

        String sub = filtered.size() + " note" + (filtered.size() == 1 ? "" : "s");
        if (searchQuery != null && searchQuery.length() > 0) {
            sub = sub + " | Search: " + searchQuery;
        } else {
            sub = sub + " | " + sortName();
        }
        drawHeader(g, "Notes", sub);

        int y = headerH() + padding();
        int bottomLimit = height - footerH() - padding();
        Font titleF = fontBold();
        Font bodyF = fontPlain();
        Font smallF = fontSmall();
        int cardPad = padding();
        int lineH = bodyF.getHeight();
        int smallH = smallF.getHeight();
        int cardH = cardPad + titleF.getHeight() + 2 + lineH + 2 + smallH + cardPad;
        int x = padding();
        int w = width - padding() * 2;

        if (filtered.size() == 0) {
            g.setFont(bodyF);
            g.setColor(t.textMuted);
            String msg = (searchQuery != null && searchQuery.length() > 0) ? "No matching notes." : "No notes yet.";
            g.drawString(msg, padding(), y + 8, Graphics.TOP | Graphics.LEFT);
            g.drawString("Open menu to create a note", padding(), y + 8 + lineH + 4, Graphics.TOP | Graphics.LEFT);
        } else {
            int i = scroll;
            int yy = y;
            while (i < filtered.size() && yy + cardH <= bottomLimit) {
                Note n = (Note) filtered.elementAt(i);
                boolean sel = (i == selected);
                drawNoteCard(g, n, x, yy, w, cardH, sel);
                yy += cardH + 4;
                i++;
            }
            // scrollbar hint
            if (filtered.size() > 0) {
                drawScrollHint(g, y, bottomLimit - y);
            }
        }

        if (confirmDelete && pendingDelete != null) {
            drawConfirmDelete(g);
            drawSoftkeys(g, "Delete", "Cancel");
        } else if (optionsMode) {
            drawOptions(g);
            drawSoftkeys(g, "Select", "Back");
        } else {
            drawSoftkeys(g, "Options", "Exit");
        }
    }

    private void drawNoteCard(Graphics g, Note n, int x, int y, int w, int h, boolean selectedRow) {
        Theme t = theme();
        int radiusPad = 0;
        if (selectedRow) {
            g.setColor(t.highlight);
            g.fillRect(x, y, w, h);
            g.setColor(t.accent);
            g.drawRect(x, y, w - 1, h - 1);
        } else {
            g.setColor(t.surface);
            g.fillRect(x, y, w, h);
            g.setColor(t.border);
            g.drawRect(x, y, w - 1, h - 1);
        }

        int innerX = x + padding();
        int innerY = y + padding();
        int innerW = w - padding() * 2;

        Font titleF = fontBold();
        Font bodyF = fontPlain();
        Font smallF = fontSmall();

        String title = n.safeTitle();
        if (n.pinned) title = "* " + title;
        g.setFont(titleF);
        g.setColor(selectedRow ? t.highlightText : t.text);
        g.drawString(trimToWidth(title, titleF, innerW), innerX, innerY, Graphics.TOP | Graphics.LEFT);

        String prev = n.preview();
        g.setFont(bodyF);
        g.setColor(selectedRow ? t.highlightText : t.textMuted);
        g.drawString(trimToWidth(prev, bodyF, innerW), innerX, innerY + titleF.getHeight() + 2, Graphics.TOP | Graphics.LEFT);

        g.setFont(smallF);
        g.setColor(selectedRow ? t.highlightText : t.textMuted);
        String meta = formatDate(n.updatedAt);
        g.drawString(trimToWidth(meta, smallF, innerW), innerX, y + h - padding() - smallF.getHeight(), Graphics.TOP | Graphics.LEFT);
    }

    private void drawScrollHint(Graphics g, int top, int areaH) {
        if (filtered.size() <= 1 || areaH <= 10) return;
        Theme t = theme();
        int trackX = width - 2;
        int trackH = areaH;
        int thumbH = Math.max(8, trackH * visibleCount() / filtered.size());
        int maxScroll = Math.max(1, filtered.size() - visibleCount());
        int thumbY = top + (trackH - thumbH) * scroll / maxScroll;
        g.setColor(t.border);
        g.fillRect(trackX, top, 2, trackH);
        g.setColor(t.accent);
        g.fillRect(trackX, thumbY, 2, thumbH);
    }

    private void drawOptions(Graphics g) {
        Theme t = theme();
        Font f = fontPlain();
        int lineH = f.getHeight() + 4;
        int boxW = width - padding() * 4;
        int boxH = lineH * options.length + padding() * 2;
        int maxH = height - headerH() - footerH() - padding() * 2;
        if (boxH > maxH) boxH = maxH;
        int boxX = (width - boxW) / 2;
        int boxY = headerH() + ((height - headerH() - footerH() - boxH) / 2);
        g.setColor(t.surface);
        g.fillRect(boxX, boxY, boxW, boxH);
        g.setColor(t.accent);
        g.drawRect(boxX, boxY, boxW - 1, boxH - 1);

        // visible window
        int visible = Math.max(1, (boxH - padding() * 2) / lineH);
        int start = 0;
        if (optionIndex >= visible) start = optionIndex - visible + 1;
        if (start < 0) start = 0;
        int maxStart = Math.max(0, options.length - visible);
        if (start > maxStart) start = maxStart;

        int y = boxY + padding();
        for (int i = start; i < options.length && i < start + visible; i++) {
            boolean sel = (i == optionIndex);
            if (sel) {
                g.setColor(t.highlight);
                g.fillRect(boxX + 2, y - 1, boxW - 4, lineH);
            }
            g.setFont(f);
            g.setColor(sel ? t.highlightText : t.text);
            g.drawString(options[i], boxX + padding(), y, Graphics.TOP | Graphics.LEFT);
            y += lineH;
        }

    }

    private void drawConfirmDelete(Graphics g) {
        Theme t = theme();
        Font f = fontPlain();
        Font bf = fontBold();
        int boxW = width - padding() * 4;
        int boxH = bf.getHeight() + f.getHeight() * 2 + padding() * 4;
        int boxX = (width - boxW) / 2;
        int boxY = (height - boxH) / 2;
        g.setColor(t.surface);
        g.fillRect(boxX, boxY, boxW, boxH);
        g.setColor(t.danger);
        g.drawRect(boxX, boxY, boxW - 1, boxH - 1);
        g.setFont(bf);
        g.setColor(t.text);
        g.drawString("Delete note?", boxX + padding(), boxY + padding(), Graphics.TOP | Graphics.LEFT);
        g.setFont(f);
        g.setColor(t.textMuted);
        String name = pendingDelete == null ? "" : pendingDelete.safeTitle();
        g.drawString(trimToWidth(name, f, boxW - padding() * 2), boxX + padding(), boxY + padding() + bf.getHeight() + 2, Graphics.TOP | Graphics.LEFT);
        g.setColor(t.text);
        g.drawString("Select=Delete  Back=Cancel", boxX + padding(), boxY + boxH - padding() - f.getHeight(), Graphics.TOP | Graphics.LEFT);
    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        if (confirmDelete) {
            handleConfirmKeys(keyCode, action);
            repaint();
            return;
        }
        if (optionsMode) {
            handleOptionsKeys(keyCode, action);
            repaint();
            return;
        }

        if (action == Canvas.UP) {
            moveSelection(-1);
        } else if (action == Canvas.DOWN) {
            moveSelection(1);
        } else if (action == Canvas.FIRE) {
            openSelected();
        } else if (isLeftSoftKey(keyCode)) {
            optionsMode = true;
            optionIndex = 0;
        } else if (isRightSoftKey(keyCode)) {
            app.exitApp();
        } else {
            // number shortcuts
            if (keyCode == Canvas.KEY_NUM1) { app.startNewNote(); }
            else if (keyCode == Canvas.KEY_NUM2) { startSearch(); }
            else if (keyCode == Canvas.KEY_NUM3) { cycleSort(); refresh(); }
        }
        repaint();
    }

    private void handleConfirmKeys(int keyCode, int action) {
        if (isLeftSoftKey(keyCode) || action == Canvas.FIRE) {
            Note n = pendingDelete;
            confirmDelete = false;
            pendingDelete = null;
            if (n != null) app.deleteNote(n);
            refresh();
            return;
        }
        if (isRightSoftKey(keyCode) || keyCode == -11) {
            confirmDelete = false;
            pendingDelete = null;
        }
    }

    private void handleOptionsKeys(int keyCode, int action) {
        if (action == Canvas.UP) {
            optionIndex--;
            if (optionIndex < 0) optionIndex = options.length - 1;
        } else if (action == Canvas.DOWN) {
            optionIndex++;
            if (optionIndex >= options.length) optionIndex = 0;
        } else if (isLeftSoftKey(keyCode) || action == Canvas.FIRE) {
            executeOption(optionIndex);
        } else if (isRightSoftKey(keyCode)) {
            optionsMode = false;
        }
    }

    private void executeOption(int idx) {
        optionsMode = false;
        Note n = getSelectedNote();
        switch (idx) {
            case 0: app.startNewNote(); break;
            case 1: openSelected(); break;
            case 2: if (n != null) app.startEditNote(n); else app.showAlert("Notes", "No note selected"); break;
            case 3:
                if (n == null) { app.showAlert("Notes", "No note selected"); }
                else { pendingDelete = n; confirmDelete = true; }
                break;
            case 4:
                if (n != null) { app.togglePin(n); refresh(); }
                else app.showAlert("Notes", "No note selected");
                break;
            case 5: startSearch(); break;
            case 6: searchQuery = ""; refresh(); break;
            case 7: cycleSort(); refresh(); break;
            case 8: app.showSettings(); break;
            case 9: app.showAbout(); break;
            case 10: app.exitApp(); break;
        }
    }

    private void moveSelection(int delta) {
        if (filtered.size() == 0) return;
        selected += delta;
        if (selected < 0) selected = 0;
        if (selected >= filtered.size()) selected = filtered.size() - 1;
        ensureVisible();
    }

    private void ensureVisible() {
        int vis = visibleCount();
        if (vis <= 0) vis = 1;
        if (selected < scroll) scroll = selected;
        if (selected >= scroll + vis) scroll = selected - vis + 1;
        int maxScroll = Math.max(0, filtered.size() - vis);
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;
    }

    private int visibleCount() {
        int y = headerH() + padding();
        int bottomLimit = height - footerH() - padding();
        int cardH = cardHeight();
        int avail = bottomLimit - y;
        if (cardH <= 0) return 1;
        int count = (avail + 4) / (cardH + 4); // include gap
        if (count < 1) count = 1;
        return count;
    }

    private int cardHeight() {
        Font titleF = fontBold();
        Font bodyF = fontPlain();
        Font smallF = fontSmall();
        int cardPad = padding();
        return cardPad + titleF.getHeight() + 2 + bodyF.getHeight() + 2 + smallF.getHeight() + cardPad;
    }

    private Note getSelectedNote() {
        if (selected < 0 || selected >= filtered.size()) return null;
        return (Note) filtered.elementAt(selected);
    }

    private void openSelected() {
        Note n = getSelectedNote();
        if (n != null) app.showNote(n);
        else app.startNewNote();
    }

    private void startSearch() {
        searchBox = new TextBox("Search notes", searchQuery == null ? "" : searchQuery, 64, TextField.ANY);
        searchOk = new Command("Apply", Command.OK, 1);
        searchCancel = new Command("Cancel", Command.CANCEL, 2);
        searchBox.addCommand(searchOk);
        searchBox.addCommand(searchCancel);
        searchBox.setCommandListener(this);
        app.getDisplay().setCurrent(searchBox);
    }

    public void commandAction(Command c, Displayable d) {
        if (d == searchBox) {
            if (c == searchOk) {
                searchQuery = searchBox.getString();
                if (searchQuery == null) searchQuery = "";
                searchQuery = searchQuery.trim();
            }
            app.getDisplay().setCurrent(this);
            refresh();
        }
    }

    private void cycleSort() {
        int m = app.getSettings().sortMode;
        m++;
        if (m > SettingsStore.SORT_OLDEST) m = SettingsStore.SORT_UPDATED;
        app.getSettings().sortMode = m;
        app.saveAll();
    }

    private String sortName() {
        switch (app.getSettings().sortMode) {
            case SettingsStore.SORT_TITLE: return "Sort: Title";
            case SettingsStore.SORT_OLDEST: return "Sort: Oldest";
            default: return "Sort: Updated";
        }
    }

    private String formatDate(long ts) {
        if (ts <= 0) return "";
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(new java.util.Date(ts));
        int y = cal.get(java.util.Calendar.YEAR);
        int m = cal.get(java.util.Calendar.MONTH) + 1;
        int d = cal.get(java.util.Calendar.DAY_OF_MONTH);
        int hh = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int mm = cal.get(java.util.Calendar.MINUTE);
        return two(d) + "/" + two(m) + "/" + String.valueOf(y) + " " + two(hh) + ":" + two(mm);
    }

    private String two(int v) {
        if (v < 10) return "0" + v;
        return String.valueOf(v);
    }
}
