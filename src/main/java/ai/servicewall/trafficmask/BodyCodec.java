package ai.servicewall.trafficmask;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/** Bytes to text and back, and {@code Content-Encoding} (gzip / deflate). */
final class BodyCodec {

    private static final Charset GB18030 = charsetOrNull("GB18030");

    private BodyCodec() {
    }

    /** Text of a body. Bytes at the end that are not complete characters are kept in {@link #tail}. */
    static final class Decoded {
        final String text;
        final Charset charset;
        final byte[] tail;

        Decoded(String text, Charset charset, byte[] tail) {
            this.text = text;
            this.charset = charset;
            this.tail = tail;
        }

        byte[] encode(String masked) {
            byte[] b = masked.getBytes(charset);
            if (tail.length == 0) {
                return b;
            }
            byte[] all = new byte[b.length + tail.length];
            System.arraycopy(b, 0, all, 0, b.length);
            System.arraycopy(tail, 0, all, b.length, tail.length);
            return all;
        }
    }

    /**
     * Decodes with the declared charset. Without one: UTF-8 (a cut character at the end is allowed),
     * then GB18030, then UTF-8 with replacement characters.
     */
    static Decoded decode(byte[] body, Charset declared) {
        if (declared != null) {
            return new Decoded(new String(body, declared), declared, new byte[0]);
        }
        for (int cut = 0; cut <= 3 && cut < body.length; cut++) {
            String s = strict(body, body.length - cut, StandardCharsets.UTF_8);
            if (s != null) {
                byte[] tail = new byte[cut];
                System.arraycopy(body, body.length - cut, tail, 0, cut);
                return new Decoded(s, StandardCharsets.UTF_8, tail);
            }
        }
        if (GB18030 != null) {
            String s = strict(body, body.length, GB18030);
            if (s != null) {
                return new Decoded(s, GB18030, new byte[0]);
            }
        }
        return new Decoded(new String(body, StandardCharsets.UTF_8), StandardCharsets.UTF_8, new byte[0]);
    }

    /** {@code true} if the bytes look like text, not like a binary file. */
    static boolean looksLikeText(byte[] body) {
        int n = Math.min(body.length, 4096);
        int control = 0;
        for (int i = 0; i < n; i++) {
            int b = body[i] & 0xff;
            if (b == 0) {
                return false;
            }
            if (b < 0x20 && b != '\n' && b != '\r' && b != '\t' && b != '\f') {
                control++;
            }
        }
        return control * 20 < Math.max(n, 1);
    }

    /** {@code null} if the encoding is not supported, the data is bad, or the result is larger than {@code maxBytes}. */
    static byte[] decompress(byte[] body, String encoding, int maxBytes) {
        String e = normalizeEncoding(encoding);
        try {
            switch (e) {
                case "":
                case "identity":
                    return body;
                case "gzip":
                case "x-gzip":
                    return readAll(new GZIPInputStream(new ByteArrayInputStream(body)), maxBytes);
                case "deflate":
                    try {
                        return readAll(new InflaterInputStream(new ByteArrayInputStream(body)), maxBytes);
                    } catch (IOException zlibFailed) {
                        // Some servers send raw deflate data without the zlib header.
                        return readAll(new InflaterInputStream(new ByteArrayInputStream(body), new Inflater(true)),
                                maxBytes);
                    }
                default:
                    return null;
            }
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    static byte[] compress(byte[] data, String encoding) {
        String e = normalizeEncoding(encoding);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(Math.max(64, data.length / 2));
            OutputStream os;
            if (e.equals("gzip") || e.equals("x-gzip")) {
                os = new GZIPOutputStream(bos);
            } else if (e.equals("deflate")) {
                os = new DeflaterOutputStream(bos);
            } else {
                return data;
            }
            os.write(data);
            os.close();
            return bos.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static boolean isIdentity(String encoding) {
        String e = normalizeEncoding(encoding);
        return e.isEmpty() || e.equals("identity");
    }

    private static String normalizeEncoding(String encoding) {
        return encoding == null ? "" : encoding.trim().toLowerCase(Locale.ROOT);
    }

    private static byte[] readAll(InputStream in, int maxBytes) throws IOException {
        try (InputStream is = in) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int total = 0;
            int r;
            try {
                while ((r = is.read(buf)) > 0) {
                    total += r;
                    if (total > maxBytes) {
                        return null;
                    }
                    bos.write(buf, 0, r);
                }
            } catch (java.io.EOFException truncated) {
                // Captured traffic is often cut: mask the part that could be read.
                if (total == 0) {
                    throw truncated;
                }
            }
            return bos.toByteArray();
        }
    }

    private static String strict(byte[] body, int length, Charset cs) {
        CharsetDecoder d = cs.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            CharBuffer cb = d.decode(ByteBuffer.wrap(body, 0, length));
            return cb.toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    private static Charset charsetOrNull(String name) {
        try {
            return Charset.forName(name);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
