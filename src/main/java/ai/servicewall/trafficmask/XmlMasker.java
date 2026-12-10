package ai.servicewall.trafficmask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Single-pass XML rewriter (no DOM, no external entities). Element and attribute names are the
 * keys; namespace prefixes are ignored. Malformed or truncated input is copied, not rejected.
 */
final class XmlMasker {

    private XmlMasker() {
    }

    static String mask(MaskEngine engine, String s, List<String> basePath, int depth) {
        List<String> path = new ArrayList<>(basePath);
        ArrayDeque<FieldAction> actions = new ArrayDeque<>();
        StringBuilder out = new StringBuilder(s.length() + 32);
        int n = s.length();
        int i = 0;
        while (i < n) {
            int lt = s.indexOf('<', i);
            if (lt < 0) {
                lt = n;
            }
            if (lt > i) {
                String raw = s.substring(i, lt);
                out.append(maskText(engine, raw, top(actions), path, depth));
                i = lt;
                continue;
            }
            if (s.startsWith("<!--", i)) {
                i = copyUntil(s, out, i, "-->", 4);
            } else if (s.startsWith("<![CDATA[", i)) {
                int end = s.indexOf("]]>", i + 9);
                int contentEnd = end < 0 ? n : end;
                String content = s.substring(i + 9, contentEnd);
                String masked = Texts.isBlank(content) ? content
                        : engine.maskByAction(top(actions), content, path, depth);
                if (masked.equals(content)) {
                    out.append(s, i, end < 0 ? n : end + 3);
                } else {
                    out.append("<![CDATA[").append(masked.replace("]]>", "]]]]><![CDATA[>"));
                    if (end >= 0) {
                        out.append("]]>");
                    }
                }
                i = end < 0 ? n : end + 3;
            } else if (s.startsWith("<?", i)) {
                i = copyUntil(s, out, i, "?>", 2);
            } else if (s.startsWith("<!", i)) {
                int j = i + 2;
                int bracket = 0;
                while (j < n) {
                    char c = s.charAt(j);
                    if (c == '[') {
                        bracket++;
                    } else if (c == ']') {
                        bracket--;
                    } else if (c == '>' && bracket <= 0) {
                        break;
                    }
                    j++;
                }
                int stop = j < n ? j + 1 : n;
                out.append(s, i, stop);
                i = stop;
            } else if (s.startsWith("</", i)) {
                i = copyUntil(s, out, i, ">", 2);
                if (!actions.isEmpty()) {
                    actions.pop();
                    path.remove(path.size() - 1);
                }
            } else if (i + 1 < n && isNameStart(s.charAt(i + 1))) {
                i = startTag(engine, s, i, out, actions, path, depth);
            } else {
                out.append('<');
                i++;
            }
        }
        String result = out.toString();
        return result.equals(s) ? s : result;
    }

    /** Writes a start tag (attributes masked) and returns the index after it. */
    private static int startTag(MaskEngine engine, String s, int i, StringBuilder out,
                                ArrayDeque<FieldAction> actions, List<String> path, int depth) {
        int n = s.length();
        int k = i + 1;
        while (k < n && !Character.isWhitespace(s.charAt(k)) && s.charAt(k) != '>' && s.charAt(k) != '/') {
            k++;
        }
        String local = localName(s.substring(i + 1, k));
        out.append(s, i, k);
        FieldAction parent = top(actions);
        path.add(local);
        FieldAction element = parent.isDetect() ? engine.resolve(path) : parent;
        boolean selfClosing = false;
        boolean closed = false;
        while (k < n) {
            char c = s.charAt(k);
            if (Character.isWhitespace(c)) {
                out.append(c);
                k++;
            } else if (c == '>') {
                out.append(c);
                k++;
                closed = true;
                break;
            } else if (c == '/' && k + 1 < n && s.charAt(k + 1) == '>') {
                out.append("/>");
                k += 2;
                selfClosing = true;
                closed = true;
                break;
            } else if (c == '/' || c == '=' || c == '"' || c == '\'') {
                out.append(c);
                k++;
            } else {
                int nameStart = k;
                while (k < n && !Character.isWhitespace(s.charAt(k)) && "=>/\"'".indexOf(s.charAt(k)) < 0) {
                    k++;
                }
                String attr = s.substring(nameStart, k);
                out.append(attr);
                while (k < n && Character.isWhitespace(s.charAt(k))) {
                    out.append(s.charAt(k++));
                }
                if (k >= n || s.charAt(k) != '=') {
                    continue;
                }
                out.append('=');
                k++;
                while (k < n && Character.isWhitespace(s.charAt(k))) {
                    out.append(s.charAt(k++));
                }
                if (k >= n) {
                    break;
                }
                char q = s.charAt(k);
                int valueStart;
                int valueEnd;
                int next;
                if (q == '"' || q == '\'') {
                    valueStart = k + 1;
                    int end = s.indexOf(q, valueStart);
                    valueEnd = end < 0 ? n : end;
                    next = end < 0 ? n : end + 1;
                } else {
                    q = 0;
                    valueStart = k;
                    int j = k;
                    while (j < n && !Character.isWhitespace(s.charAt(j)) && s.charAt(j) != '>') {
                        j++;
                    }
                    valueEnd = j;
                    next = j;
                }
                String raw = s.substring(valueStart, valueEnd);
                String masked = maskAttribute(engine, attr, raw, element, path, depth);
                if (q != 0) {
                    out.append(q);
                }
                out.append(masked);
                if (q != 0 && next > valueEnd) {
                    out.append(q);
                }
                k = next;
            }
        }
        path.remove(path.size() - 1);
        if (closed && !selfClosing) {
            actions.push(element);
            path.add(local);
        }
        return k;
    }

    private static String maskAttribute(MaskEngine engine, String attr, String raw, FieldAction element,
                                        List<String> elementPath, int depth) {
        if (attr.equals("xmlns") || attr.startsWith("xmlns:") || raw.isEmpty()) {
            return raw;
        }
        FieldAction action = element.isDetect() ? engine.rules.resolveChild(elementPath, localName(attr)) : element;
        String value = Texts.xmlUnescape(raw);
        String masked = engine.maskByAction(action, value, elementPath, depth);
        return masked.equals(value) ? raw : Texts.xmlEscape(masked);
    }

    private static String maskText(MaskEngine engine, String raw, FieldAction action, List<String> path, int depth) {
        if (Texts.isBlank(raw)) {
            return raw;
        }
        String value = Texts.xmlUnescape(raw);
        String masked = engine.maskByAction(action, value, path, depth);
        return masked.equals(value) ? raw : Texts.xmlEscape(masked);
    }

    private static FieldAction top(ArrayDeque<FieldAction> actions) {
        FieldAction a = actions.peek();
        return a == null ? FieldAction.DETECT : a;
    }

    private static int copyUntil(String s, StringBuilder out, int i, String end, int skip) {
        int e = s.indexOf(end, i + skip);
        int stop = e < 0 ? s.length() : e + end.length();
        out.append(s, i, stop);
        return stop;
    }

    private static boolean isNameStart(char c) {
        return Character.isLetter(c) || c == '_' || c == ':';
    }

    private static String localName(String qName) {
        int colon = qName.lastIndexOf(':');
        return colon >= 0 ? qName.substring(colon + 1) : qName;
    }
}
