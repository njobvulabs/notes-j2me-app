public class Note {
    public String id;
    public String title;
    public String body;
    public long createdAt;
    public long updatedAt;
    public boolean pinned;

    public Note() {
        id = "";
        title = "";
        body = "";
        createdAt = 0;
        updatedAt = 0;
        pinned = false;
    }

    public String safeTitle() {
        if (title != null && title.trim().length() > 0) {
            return title.trim();
        }
        if (body != null && body.trim().length() > 0) {
            String t = body.trim();
            int nl = t.indexOf('\n');
            if (nl > 0) t = t.substring(0, nl);
            if (t.length() > 24) t = t.substring(0, 24) + "...";
            return t;
        }
        return "Untitled note";
    }

    public String preview() {
        if (body == null) return "";
        String p = body;
        StringBuffer sb = new StringBuffer();
        boolean ws = false;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t' || c == ' ') {
                if (!ws && sb.length() > 0) {
                    sb.append(' ');
                    ws = true;
                }
            } else {
                sb.append(c);
                ws = false;
            }
            if (sb.length() > 60) break;
        }
        String s = sb.toString().trim();
        if (p.length() > s.length()) {
            if (s.length() > 57) s = s.substring(0, 57);
            if (s.length() > 0) s = s + "...";
        }
        return s;
    }
}
