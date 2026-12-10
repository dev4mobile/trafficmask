package ai.servicewall.trafficmask;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Single-pass JSON rewriter. It keeps the original text (spaces, key order, escapes) and changes
 * only values that must be masked. It accepts truncated input (captured traffic is often cut)
 * and several top-level values (NDJSON).
 */
final class JsonMasker {

    private static final class Frame {
        final boolean object;
        /** Action of the value that holds this container: a rule or an exclusion applies to all children. */
        final FieldAction inherited;
        /** Object only: action for the value of the current key. */
        FieldAction current;
        boolean expectKey;

        Frame(boolean object, FieldAction inherited) {
            this.object = object;
            this.inherited = inherited;
            this.current = inherited;
            this.expectKey = object;
        }
    }

    private JsonMasker() {
    }

    /** @return the masked text, or {@code null} if the text is not JSON */
    static String mask(MaskEngine engine, String s, List<String> basePath, int depth) {
        char first = Texts.firstNonSpace(s);
        if (!(first == '{' || first == '[' || first == '"' || first == '-' || (first >= '0' && first <= '9')
                || first == 't' || first == 'f' || first == 'n')) {
            return null;
        }
        List<String> path = new ArrayList<>(basePath);
        ArrayDeque<Frame> stack = new ArrayDeque<>();
        StringBuilder out = new StringBuilder(s.length() + 32);
        boolean changed = false;
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            Frame top = stack.peek();
            switch (c) {
                case '{':
                case '[': {
                    if (top != null && top.object && top.expectKey) {
                        return null;
                    }
                    FieldAction a = valueAction(top);
                    Frame f = new Frame(c == '{', a);
                    stack.push(f);
                    if (f.object) {
                        path.add("");
                    }
                    out.append(c);
                    i++;
                    break;
                }
                case '}':
                case ']': {
                    if (top == null || top.object != (c == '}')) {
                        return null;
                    }
                    stack.pop();
                    if (top.object) {
                        path.remove(path.size() - 1);
                    }
                    out.append(c);
                    i++;
                    break;
                }
                case '"': {
                    int end = findStringEnd(s, i);
                    boolean terminated = end >= 0;
                    int contentEnd = terminated ? end : n;
                    int next = terminated ? end + 1 : n;
                    String text = Texts.jsonUnescape(s, i + 1, contentEnd);
                    String masked;
                    if (top != null && top.object && top.expectKey) {
                        path.set(path.size() - 1, text);
                        top.current = top.inherited.isDetect() ? engine.resolve(path) : top.inherited;
                        top.expectKey = false;
                        masked = top.current.keep ? text : engine.detect(text);
                    } else {
                        masked = engine.maskByAction(valueAction(top), text, path, depth);
                    }
                    if (masked.equals(text)) {
                        out.append(s, i, next);
                    } else {
                        changed = true;
                        out.append('"');
                        Texts.jsonEscape(masked, out);
                        if (terminated) {
                            out.append('"');
                        }
                    }
                    i = next;
                    break;
                }
                case ',':
                    if (top != null && top.object) {
                        top.expectKey = true;
                    }
                    out.append(c);
                    i++;
                    break;
                case ':':
                    out.append(c);
                    i++;
                    break;
                default:
                    if (c == '-' || (c >= '0' && c <= '9')) {
                        int j = i + 1;
                        while (j < n && isNumberChar(s.charAt(j))) {
                            j++;
                        }
                        String number = s.substring(i, j);
                        FieldAction a = valueAction(top);
                        String masked = a.keep ? number : engine.maskByAction(a, number, path, depth);
                        if (masked.equals(number)) {
                            out.append(number);
                        } else {
                            // A masked number is no longer a number: write it as a string.
                            changed = true;
                            out.append('"');
                            Texts.jsonEscape(masked, out);
                            out.append('"');
                        }
                        i = j;
                    } else if (c >= 'a' && c <= 'z') {
                        int j = i + 1;
                        while (j < n && s.charAt(j) >= 'a' && s.charAt(j) <= 'z') {
                            j++;
                        }
                        String word = s.substring(i, j);
                        if (!isLiteral(word, j == n)) {
                            return null;
                        }
                        out.append(word);
                        i = j;
                    } else if (Character.isWhitespace(c) || c == '﻿') {
                        out.append(c);
                        i++;
                    } else {
                        return null;
                    }
            }
        }
        return changed ? out.toString() : s;
    }

    private static FieldAction valueAction(Frame top) {
        if (top == null) {
            return FieldAction.DETECT;
        }
        return top.object ? top.current : top.inherited;
    }

    private static int findStringEnd(String s, int quote) {
        int n = s.length();
        int j = quote + 1;
        while (j < n) {
            char c = s.charAt(j);
            if (c == '\\') {
                j += 2;
            } else if (c == '"') {
                return j;
            } else {
                j++;
            }
        }
        return -1;
    }

    private static boolean isNumberChar(char c) {
        return (c >= '0' && c <= '9') || c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-';
    }

    private static boolean isLiteral(String w, boolean atEnd) {
        if (w.equals("true") || w.equals("false") || w.equals("null")) {
            return true;
        }
        // A literal cut at the end of truncated input.
        return atEnd && ("true".startsWith(w) || "false".startsWith(w) || "null".startsWith(w));
    }
}
