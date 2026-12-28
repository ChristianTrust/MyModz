package com.christian.vaultpause.rename;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java word replacement rules for Vault term renames:
 * <ul>
 *   <li>god / gods -&gt; angel / angels</li>
 *   <li>idol / idols -&gt; token / tokens</li>
 *   <li>altar / altars -&gt; nexus / nexuses</li>
 * </ul>
 * Preserves case, handles possessives, fixes indefinite articles (a/an) directly before a replaced
 * word, skips compound words such as Godaxe / Godsword, and skips known Botania phrases.
 */
public final class TermRenameRules {
    private static final String[] BOTANIA_DENYLIST = {
            "runic altar",
            "runic altars",
            "altar can craft",
            "upon the altar",
            "mana at the altar",
            "the altar has received",
            "the altar is accepting",
            "hexes on their altars",
            "realm of the gods",
            "says that the gods",
            "don't need gods",
            "god-slaying",
            "functioning as an altar",
            "gift from the gods",
            "thunder god",
            "trickster god",
            "father god"
    };

    private TermRenameRules() {
    }

    public record TextEdit(int start, int end, String replacement) {
    }

    /**
     * Zero-allocation case-insensitive pre-check for the three root stems ("god", "idol", "altar").
     */
    public static boolean mightContainTerm(CharSequence text) {
        int len = text.length();
        if (len < 3) {
            return false;
        }
        for (int i = 0; i <= len - 3; i++) {
            char c = toLowerAscii(text.charAt(i));
            if (c == 'g') {
                if (toLowerAscii(text.charAt(i + 1)) == 'o'
                        && toLowerAscii(text.charAt(i + 2)) == 'd') {
                    return true;
                }
            } else if (c == 'i' && i <= len - 4) {
                if (toLowerAscii(text.charAt(i + 1)) == 'd'
                        && toLowerAscii(text.charAt(i + 2)) == 'o'
                        && toLowerAscii(text.charAt(i + 3)) == 'l') {
                    return true;
                }
            } else if (c == 'a' && i <= len - 5) {
                if (toLowerAscii(text.charAt(i + 1)) == 'l'
                        && toLowerAscii(text.charAt(i + 2)) == 't'
                        && toLowerAscii(text.charAt(i + 3)) == 'a'
                        && toLowerAscii(text.charAt(i + 4)) == 'r') {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Rewrites a String, preserving any legacy §-formatting codes (including between an article
     * and a replaced word, and inside Botania denylisted phrases).
     */
    public static String rewrite(String text) {
        if (text == null || text.length() < 3) {
            return text;
        }
        if (text.indexOf('§') < 0) {
            if (!mightContainTerm(text)) {
                return text;
            }
            List<TextEdit> edits = computeEdits(text);
            if (edits.isEmpty()) {
                return text;
            }
            return applyPlainEdits(text, edits);
        }

        // Strip §. codes while mapping each plain-text char index back to its original index.
        int origLen = text.length();
        StringBuilder plain = new StringBuilder(origLen);
        int[] plainToOrig = new int[origLen];
        int plainLen = 0;
        for (int i = 0; i < origLen; i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < origLen) {
                i++; // skip formatting code char
                continue;
            }
            plain.append(c);
            plainToOrig[plainLen++] = i;
        }
        if (plainLen < 3 || !mightContainTerm(plain)) {
            return text;
        }
        List<TextEdit> edits = computeEdits(plain.toString());
        if (edits.isEmpty()) {
            return text;
        }

        // Splice each edit into the original string, keeping any §. codes between edits intact.
        StringBuilder out = new StringBuilder(origLen + 16);
        int origCursor = 0;
        for (TextEdit edit : edits) {
            int origStart = plainToOrig[edit.start()];
            int origEnd = plainToOrig[edit.end() - 1] + 1;
            out.append(text, origCursor, origStart);
            // Preserve any §. codes that happened to sit inside the replaced word itself.
            for (int k = origStart; k < origEnd; k++) {
                if (text.charAt(k) == '§' && k + 1 < origEnd) {
                    out.append('§').append(text.charAt(k + 1));
                    k++;
                }
            }
            out.append(edit.replacement());
            origCursor = origEnd;
        }
        out.append(text, origCursor, origLen);
        return out.toString();
    }

    /**
     * Computes non-overlapping, sorted edits on plain text (no §-codes).
     * Article edits (a &lt;-&gt; an) and word edits are emitted as separate edits so callers
     * rendering styled text keep each span's own Style intact.
     */
    public static List<TextEdit> computeEdits(String plainText) {
        if (plainText == null || plainText.length() < 3 || !mightContainTerm(plainText)) {
            return List.of();
        }
        int len = plainText.length();
        // ASCII-only lowercasing keeps every index aligned (Locale.ROOT lowercasing can change length, e.g. U+0130).
        String lower = asciiLower(plainText);
        int[] deniedSpans = null; // lazy-initialized pairs [start0, end0, start1, end1, ...]

        List<TextEdit> edits = null;
        int i = 0;
        while (i < len) {
            if (!isWordChar(plainText.charAt(i))) {
                i++;
                continue;
            }
            int wordStart = i;
            while (i < len && isWordChar(plainText.charAt(i))) {
                i++;
            }
            int wordEnd = i;
            int wordLen = wordEnd - wordStart;
            if (wordLen < 3 || wordLen > 6) {
                continue;
            }

            TermMatch match = matchTerm(lower, wordStart, wordLen);
            if (match == null) {
                continue;
            }

            if (deniedSpans == null) {
                deniedSpans = findDeniedSpans(lower);
            }
            if (overlapsDenied(wordStart, wordEnd, deniedSpans)) {
                continue;
            }

            if (edits == null) {
                edits = new ArrayList<>(4);
            }

            // Check for an immediately preceding indefinite article ("a" or "an") separated only by spaces.
            TextEdit articleEdit = computeArticleEdit(plainText, lower, wordStart, match.needsAn);
            if (articleEdit != null) {
                edits.add(articleEdit);
            }

            String originalWord = plainText.substring(wordStart, wordEnd);
            edits.add(new TextEdit(wordStart, wordEnd, applyCase(originalWord, match.replacement)));
        }

        return edits == null ? List.of() : edits;
    }

    private static TextEdit computeArticleEdit(String plainText, String lower, int wordStart, boolean needsAn) {
        int p = wordStart - 1;
        if (p < 0 || !Character.isWhitespace(plainText.charAt(p))) {
            return null;
        }
        while (p >= 0 && Character.isWhitespace(plainText.charAt(p))) {
            p--;
        }
        if (p < 0 || !isWordChar(plainText.charAt(p))) {
            return null;
        }
        int artEnd = p + 1;
        int artStart = p;
        while (artStart > 0 && isWordChar(plainText.charAt(artStart - 1))) {
            artStart--;
        }
        int artLen = artEnd - artStart;
        if (needsAn) {
            if (artLen == 1 && lower.charAt(artStart) == 'a') {
                String origArt = plainText.substring(artStart, artEnd);
                // If the whole following word is ALL CAPS and article is "A", prefer "AN" (e.g. "A GOD" -> "AN ANGEL");
                // otherwise "A" -> "An", "a" -> "an".
                String rep;
                if (Character.isUpperCase(origArt.charAt(0))) {
                    rep = isAllUpperWord(plainText, wordStart) ? "AN" : "An";
                } else {
                    rep = "an";
                }
                return new TextEdit(artStart, artEnd, rep);
            }
        } else {
            if (artLen == 2 && lower.charAt(artStart) == 'a' && lower.charAt(artStart + 1) == 'n') {
                String origArt = plainText.substring(artStart, artEnd);
                String rep = Character.isUpperCase(origArt.charAt(0)) ? "A" : "a";
                return new TextEdit(artStart, artEnd, rep);
            }
        }
        return null;
    }

    private static boolean isAllUpperWord(String text, int start) {
        int len = text.length();
        boolean sawLetter = false;
        for (int i = start; i < len && isWordChar(text.charAt(i)); i++) {
            char c = text.charAt(i);
            if (Character.isLetter(c)) {
                sawLetter = true;
                if (!Character.isUpperCase(c)) {
                    return false;
                }
            }
        }
        return sawLetter;
    }

    private static String applyCase(String original, String replacementLower) {
        boolean allUpper = true;
        boolean sawLetter = false;
        for (int i = 0; i < original.length(); i++) {
            char c = original.charAt(i);
            if (Character.isLetter(c)) {
                sawLetter = true;
                if (!Character.isUpperCase(c)) {
                    allUpper = false;
                    break;
                }
            }
        }
        if (sawLetter && allUpper) {
            return replacementLower.toUpperCase(Locale.ROOT);
        }
        if (!original.isEmpty() && Character.isUpperCase(original.charAt(0))) {
            return Character.toUpperCase(replacementLower.charAt(0)) + replacementLower.substring(1);
        }
        return replacementLower;
    }

    private static TermMatch matchTerm(String lower, int start, int len) {
        return switch (len) {
            case 3 -> lower.regionMatches(start, "god", 0, 3) ? TermMatch.GOD : null;
            case 4 -> {
                if (lower.regionMatches(start, "gods", 0, 4)) yield TermMatch.GODS;
                if (lower.regionMatches(start, "idol", 0, 4)) yield TermMatch.IDOL;
                yield null;
            }
            case 5 -> {
                if (lower.regionMatches(start, "idols", 0, 5)) yield TermMatch.IDOLS;
                if (lower.regionMatches(start, "altar", 0, 5)) yield TermMatch.ALTAR;
                yield null;
            }
            case 6 -> lower.regionMatches(start, "altars", 0, 6) ? TermMatch.ALTARS : null;
            default -> null;
        };
    }

    private enum TermMatch {
        GOD("angel", true),
        GODS("angels", true),
        IDOL("token", false),
        IDOLS("tokens", false),
        ALTAR("nexus", false),
        ALTARS("nexuses", false);

        final String replacement;
        final boolean needsAn;

        TermMatch(String replacement, boolean needsAn) {
            this.replacement = replacement;
            this.needsAn = needsAn;
        }
    }

    private static int[] findDeniedSpans(String lower) {
        List<Integer> spans = null;
        for (String phrase : BOTANIA_DENYLIST) {
            int idx = lower.indexOf(phrase);
            while (idx >= 0) {
                int end = idx + phrase.length();
                boolean startBoundary = idx == 0 || !isWordChar(lower.charAt(idx - 1));
                boolean endBoundary = end == lower.length() || !isWordChar(lower.charAt(end));
                if (startBoundary && endBoundary) {
                    if (spans == null) {
                        spans = new ArrayList<>(4);
                    }
                    spans.add(idx);
                    spans.add(end);
                }
                idx = lower.indexOf(phrase, idx + 1);
            }
        }
        if (spans == null) {
            return new int[0];
        }
        int[] out = new int[spans.size()];
        for (int i = 0; i < spans.size(); i++) {
            out[i] = spans.get(i);
        }
        return out;
    }

    private static boolean overlapsDenied(int start, int end, int[] deniedSpans) {
        for (int i = 0; i < deniedSpans.length; i += 2) {
            if (start < deniedSpans[i + 1] && end > deniedSpans[i]) {
                return true;
            }
        }
        return false;
    }

    private static String applyPlainEdits(String text, List<TextEdit> edits) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        int cursor = 0;
        for (TextEdit edit : edits) {
            out.append(text, cursor, edit.start());
            out.append(edit.replacement());
            cursor = edit.end();
        }
        out.append(text, cursor, text.length());
        return out.toString();
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static String asciiLower(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            if (c >= 'A' && c <= 'Z') {
                chars[i] = (char) (c + 32);
            }
        }
        return new String(chars);
    }

    private static char toLowerAscii(char c) {
        return (c >= 'A' && c <= 'Z') ? (char) (c + 32) : c;
    }
}
