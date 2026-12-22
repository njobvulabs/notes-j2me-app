import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;

public class NoteViewCanvas extends BaseCanvas {
    private Note note;
    private int scrollY = 0;
    private int totalHeight = 0;

    private boolean optionsMode = false;
    private String[] options;
    private int optionIndex = 0;

    private boolean confirmDelete = false;

    public NoteViewCanvas(NotesMidlet app) {
        super(app);
        options = new String[] {
            "Edit",
            "Delete",
            "Pin/Unpin",
            "Toggle theme",
            "Copy/Export text",
            "Settings",
            "Back to list"
        };
    }

    public void setNote(Note note) {
        this.note = note;
        this.scrollY = 0;
        this.optionsMode = false;
        this.confirmDelete = false;
        repaint();
    }

    protected void paint(Graphics g) {
        width = getWidth();
        height = getHeight();
        Theme t = theme();
        drawBackground(g);

        String title = note == null ? "Note" : note.safeTitle();
        String sub = note == null ? "" : (note.pinned ? "Pinned" : "");
        drawHeader(g, trimToWidth(title, fontBold(), width - padding() * 2), sub);

        int contentTop = headerH() + padding();
        int contentBottom = height - footerH() - padding();
        int contentH = contentBottom - contentTop;
        int x = padding();
        int w = width - padding() * 2;

        Font bodyF = fontPlain();
        Font metaF = fontSmall();
        g.setFont(bodyF);

        String body = (note == null || note.body == null) ? "" : note.body;
        String meta = buildMeta();
        int metaH = metaF.getHeight() + 4;
        int y = contentTop - scrollY;

        // meta
        g.setFont(metaF);
        g.setColor(t.textMuted);
        g.drawString(trimToWidth(meta, metaF, w), x, y, Graphics.TOP | Graphics.LEFT);
        y += metaH;

        // body
        g.setFont(bodyF);
        int lineH = bodyF.getHeight();
        // draw wrapped and compute total
        int bodyStartY = y;
        y = drawWrappedAndCount(g, body, x, y, w, lineH, t.text, contentTop, contentBottom);
        totalHeight = metaH + (y - bodyStartY) + padding();
        if (totalHeight < contentH) totalHeight = contentH;

        // scrollbar
        drawScrollbar(g, contentTop, contentH);

        if (confirmDelete) {
            drawConfirm(g);
            drawSoftkeys(g, "Delete", "Cancel");
        } else if (optionsMode) {
            drawOptions(g);
            drawSoftkeys(g, "Select", "Back");
        } else {
            drawSoftkeys(g, "Options", "Back");
        }
    }

    private int drawWrappedAndCount(Graphics g, String text, int x, int y, int maxW, int lineH, int color, int topLimit, int bottomLimit) {
        Font f = g.getFont();
        g.setColor(color);
        if (text == null || text.length() == 0) {
            if (y >= topLimit && y + lineH <= bottomLimit) {
                g.setColor(theme().textMuted);
                g.drawString("(Empty note)", x, y, Graphics.TOP | Graphics.LEFT);
            }
            return y + lineH;
        }
        int start = 0;
        int len = text.length();
        while (start < len) {
            int nl = text.indexOf('\n', start);
            String segment;
            int nextStart;
            if (nl == -1) {
                segment = text.substring(start);
                nextStart = len;
            } else {
                segment = text.substring(start, nl);
                nextStart = nl + 1;
            }
            if (segment.length() == 0) {
                if (y + lineH >= topLimit && y <= bottomLimit) {
                    // blank line
                }
                y += lineH;
                start = nextStart;
                continue;
            }
            int consumed = 0;
            while (consumed < segment.length()) {
                int end = segment.length();
                while (end > consumed && f.stringWidth(segment.substring(consumed, end)) > maxW) {
                    int space = segment.lastIndexOf(' ', end - 1);
                    if (space > consumed) end = space;
                    else end--;
                }
                if (end <= consumed) end = Math.min(consumed + 1, segment.length());
                String part = segment.substring(consumed, end).trim();
                if (part.length() > 0 || consumed == 0) {
                    if (y + lineH >= topLimit && y <= bottomLimit) {
                        g.setColor(color);
                        g.drawString(part, x, y, Graphics.TOP | Graphics.LEFT);
                    }
                    y += lineH;
                }
                consumed = end;
                while (consumed < segment.length() && segment.charAt(consumed) == ' ') consumed++;
            }
            start = nextStart;
            if (start >= len && nl != -1 && nl == len - 1) {
                // trailing newline
                y += lineH;
            }
        }
        return y;
    }

    private void drawScrollbar(Graphics g, int top, int areaH) {
        Theme t = theme();
        if (totalHeight <= areaH || areaH <= 10) return;
        int trackX = width - 2;
        int thumbH = Math.max(8, areaH * areaH / totalHeight);
        int maxScroll = Math.max(1, totalHeight - areaH);
        int thumbY = top + (areaH - thumbH) * scrollY / maxScroll;
        g.setColor(t.border);
        g.fillRect(trackX, top, 2, areaH);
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

        int visible = Math.max(1, (boxH - padding() * 2) / lineH);
        int start = 0;
        if (optionIndex >= visible) start = optionIndex - visible + 1;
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

    private void drawConfirm(Graphics g) {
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
        String name = note == null ? "" : note.safeTitle();
        g.drawString(trimToWidth(name, f, boxW - padding() * 2), boxX + padding(), boxY + padding() + bf.getHeight() + 2, Graphics.TOP | Graphics.LEFT);
        g.setColor(t.text);
        g.drawString("Select=Delete  Back=Cancel", boxX + padding(), boxY + boxH - padding() - f.getHeight(), Graphics.TOP | Graphics.LEFT);

    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        if (confirmDelete) {
            if (isLeftSoftKey(keyCode) || action == Canvas.FIRE) {
                Note n = note;
                confirmDelete = false;
                app.deleteNote(n);
                return;
            }
            if (isRightSoftKey(keyCode)) {
                confirmDelete = false;
                repaint();
                return;
            }
            return;
        }
        if (optionsMode) {
            handleOptionsKeys(keyCode, action);
            repaint();
            return;
        }

        if (action == Canvas.UP) {
            scrollBy(-lineStep());
        } else if (action == Canvas.DOWN) {
            scrollBy(lineStep());
        } else if (action == Canvas.FIRE) {
            if (note != null) app.startEditNote(note);
        } else if (isLeftSoftKey(keyCode)) {
            optionsMode = true;
            optionIndex = 0;
        } else if (isRightSoftKey(keyCode)) {
            app.showList();
        } else if (keyCode == Canvas.KEY_NUM2) {
            scrollBy(-lineStep());
        } else if (keyCode == Canvas.KEY_NUM8) {
            scrollBy(lineStep());
        }
        repaint();
    }

    protected void keyRepeated(int keyCode) {
        int action = safeGameAction(keyCode);
        if (!optionsMode && !confirmDelete) {
            if (action == Canvas.UP) { scrollBy(-lineStep()); repaint(); }
            else if (action == Canvas.DOWN) { scrollBy(lineStep()); repaint(); }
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
        switch (idx) {
            case 0: if (note != null) app.startEditNote(note); break;
            case 1: if (note != null) confirmDelete = true; break;
            case 2:
                if (note != null) { app.togglePin(note); app.saveAll(); repaint(); }
                break;
            case 3:
                int t = app.getSettings().theme + 1;
                if (t > Theme.SEPIA) t = Theme.DAY;
                app.getSettings().theme = t;
                app.saveAll();
                repaint();
                break;
            case 4:
                showExport();
                break;
            case 5:
                app.showSettings();
                break;
            case 6:
                app.showList();
                break;
        }
    }

    private void showExport() {
        if (note == null) return;
        String text = note.safeTitle() + "\n\n" + (note.body == null ? "" : note.body);
        // Editable TextBox allows native select/copy on some devices; also lets user trim before copying.
        final javax.microedition.lcdui.TextBox tb = new javax.microedition.lcdui.TextBox("Export / Copy", text, 4096, javax.microedition.lcdui.TextField.ANY);
        final javax.microedition.lcdui.Command back = new javax.microedition.lcdui.Command("Back", javax.microedition.lcdui.Command.BACK, 1);
        final javax.microedition.lcdui.Command edit = new javax.microedition.lcdui.Command("Edit note", javax.microedition.lcdui.Command.OK, 2);
        tb.addCommand(back);
        tb.addCommand(edit);
        tb.setCommandListener(new javax.microedition.lcdui.CommandListener() {
            public void commandAction(javax.microedition.lcdui.Command c, javax.microedition.lcdui.Displayable d) {
                if (c == edit) {
                    app.startEditNote(note);
                } else {
                    app.getDisplay().setCurrent(NoteViewCanvas.this);
                }
            }
        });
        app.getDisplay().setCurrent(tb);
    }

    private void scrollBy(int delta) {
        int areaH = height - headerH() - footerH() - padding() * 2;
        int maxScroll = Math.max(0, totalHeight - areaH);
        scrollY += delta;
        if (scrollY < 0) scrollY = 0;
        if (scrollY > maxScroll) scrollY = maxScroll;
    }

    private int lineStep() {
        return Math.max(8, fontPlain().getHeight());
    }

    private String buildMeta() {
        if (note == null) return "";
        StringBuffer sb = new StringBuffer();
        sb.append("Updated: ").append(formatDate(note.updatedAt));
        sb.append("  |  ").append(countWords(note.body)).append(" words");
        return sb.toString();
    }

    private int countWords(String s) {
        if (s == null) return 0;
        int count = 0;
        boolean inWord = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean ws = (c == ' ' || c == '\n' || c == '\r' || c == '\t');
            if (!ws && !inWord) {
                count++;
                inWord = true;
            } else if (ws) {
                inWord = false;
            }
        }
        return count;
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
