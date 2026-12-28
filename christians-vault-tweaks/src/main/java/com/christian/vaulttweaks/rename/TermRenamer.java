package com.christian.vaulttweaks.rename;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Client-side draw-time text rewriter for Font hooks.
 * Skips rewriting while rendering or measuring inside text-input widgets.
 *
 * <p>Every entry point first runs a cheap allocation-free scan for the term stems and returns
 * immediately when none is present, so unrelated text never allocates or enters a cache.
 * Caches are bounded; the weak caches store {@link #UNCHANGED} instead of the key itself so
 * unchanged entries do not pin their keys and can be garbage-collected.
 */
public final class TermRenamer {
    private static final int MAX_CACHE_ENTRIES = 512;

    /** Marker stored in weak caches when the input needs no rewrite. */
    private static final Object UNCHANGED = new Object();

    private static final ThreadLocal<Integer> SUPPRESS_DEPTH = ThreadLocal.withInitial(() -> 0);

    private static final Map<String, String> STRING_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            }
    );

    private static final Map<FormattedCharSequence, Object> SEQUENCE_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>(128));

    private static final Map<FormattedText, Object> FORMATTED_TEXT_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>(128));

    private TermRenamer() {
    }

    public static void enterTextInput() {
        SUPPRESS_DEPTH.set(SUPPRESS_DEPTH.get() + 1);
    }

    public static void exitTextInput() {
        int depth = SUPPRESS_DEPTH.get() - 1;
        SUPPRESS_DEPTH.set(Math.max(0, depth));
    }

    public static boolean isActive() {
        return TermRenameConfig.isEnabled() && SUPPRESS_DEPTH.get() == 0;
    }

    private static boolean lastEnglish = true;

    /** True when the client language is English. Defaults to English before the client exists. */
    public static boolean englishClient() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.options == null || mc.options.languageCode == null) {
                return true;
            }
            String code = mc.options.languageCode;
            return code.regionMatches(true, 0, "en_", 0, 3) || code.equalsIgnoreCase("en");
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static void refreshLanguage() {
        boolean english = englishClient();
        if (english != lastEnglish) {
            lastEnglish = english;
            STRING_CACHE.clear();
            synchronized (SEQUENCE_CACHE) {
                SEQUENCE_CACHE.clear();
            }
            synchronized (FORMATTED_TEXT_CACHE) {
                FORMATTED_TEXT_CACHE.clear();
            }
        }
    }

    public static String rewriteString(String text) {
        if (text == null || text.length() < 3 || !isActive()) {
            return text;
        }
        refreshLanguage();
        // Pre-check before touching the cache so unrelated strings never fill it.
        if (!mightContainTermSkippingCodes(text)) {
            return text;
        }
        String cached = STRING_CACHE.get(text);
        if (cached != null) {
            return cached;
        }
        String rewritten = TermRenameRules.rewrite(text, lastEnglish);
        STRING_CACHE.put(text, rewritten);
        return rewritten;
    }

    public static FormattedCharSequence rewriteSequence(FormattedCharSequence sequence) {
        if (sequence == null || !isActive()) {
            return sequence;
        }
        refreshLanguage();
        // Cheap scan first: no boxing and no per-character lists unless a term might be present.
        if (!sequenceMightContainTerm(sequence)) {
            return sequence;
        }
        Object cached = SEQUENCE_CACHE.get(sequence);
        if (cached != null) {
            return cached == UNCHANGED ? sequence : (FormattedCharSequence) cached;
        }

        // Collect code points and styles from the sequence.
        StringBuilder plain = new StringBuilder();
        List<Integer> codePoints = new ArrayList<>();
        List<Style> styles = new ArrayList<>();
        List<Integer> charToCpIndex = new ArrayList<>();

        sequence.accept((index, style, codePoint) -> {
            int cpIdx = codePoints.size();
            codePoints.add(codePoint);
            styles.add(style);
            if (Character.isSupplementaryCodePoint(codePoint)) {
                plain.append(Character.highSurrogate(codePoint));
                plain.append(Character.lowSurrogate(codePoint));
                charToCpIndex.add(cpIdx);
                charToCpIndex.add(cpIdx);
            } else {
                plain.append((char) codePoint);
                charToCpIndex.add(cpIdx);
            }
            return true;
        });

        FormattedCharSequence result = sequence;
        List<TermRenameRules.TextEdit> edits = TermRenameRules.computeEdits(plain.toString(), lastEnglish, false);
        if (!edits.isEmpty()) {
            result = buildRewrittenSequence(codePoints, styles, charToCpIndex, edits);
        }

        synchronized (SEQUENCE_CACHE) {
            if (SEQUENCE_CACHE.size() >= MAX_CACHE_ENTRIES) {
                SEQUENCE_CACHE.clear();
            }
            SEQUENCE_CACHE.put(sequence, result == sequence ? UNCHANGED : result);
        }
        return result;
    }

    public static FormattedText rewriteFormattedText(FormattedText text) {
        if (text == null || !isActive()) {
            return text;
        }
        refreshLanguage();
        // Cheap scan first: no per-character style list unless a term might be present.
        if (!formattedTextMightContainTerm(text)) {
            return text;
        }
        Object cached = FORMATTED_TEXT_CACHE.get(text);
        if (cached != null) {
            return cached == UNCHANGED ? text : (FormattedText) cached;
        }

        StringBuilder plain = new StringBuilder();
        List<Style> charStyles = new ArrayList<>();

        text.visit((style, content) -> {
            for (int i = 0; i < content.length(); i++) {
                plain.append(content.charAt(i));
                charStyles.add(style);
            }
            return Optional.empty();
        }, Style.EMPTY);

        FormattedText result = text;
        String plainStr = plain.toString();
        List<TermRenameRules.TextEdit> edits = TermRenameRules.computeEdits(plainStr, lastEnglish, false);
        if (!edits.isEmpty()) {
            result = buildRewrittenFormattedText(plainStr, charStyles, edits);
        }

        synchronized (FORMATTED_TEXT_CACHE) {
            if (FORMATTED_TEXT_CACHE.size() >= MAX_CACHE_ENTRIES) {
                FORMATTED_TEXT_CACHE.clear();
            }
            FORMATTED_TEXT_CACHE.put(text, result == text ? UNCHANGED : result);
        }
        return result;
    }

    // ---- allocation-free pre-checks -------------------------------------------------------

    /**
     * Scans a String for the first word of any rename rule (case-insensitive), skipping legacy
     * section-sign formatting codes so a term split by a code is still detected.
     */
    private static boolean mightContainTermSkippingCodes(String text) {
        if (text.indexOf('§') < 0) {
            return TermRenameRules.mightContainTerm(text);
        }
        TermRenameRules.Scanner scanner = SCANNER.get();
        scanner.reset();
        int len = text.length();
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < len) {
                i++;
                continue;
            }
            if (scanner.accept(c)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sequenceMightContainTerm(FormattedCharSequence sequence) {
        TermRenameRules.Scanner scanner = SCANNER.get();
        scanner.reset();
        sequence.accept((index, style, codePoint) -> !scanner.accept(codePoint < 0x10000 ? (char) codePoint : '\0'));
        return scanner.found();
    }

    private static boolean formattedTextMightContainTerm(FormattedText text) {
        TermRenameRules.Scanner scanner = SCANNER.get();
        scanner.reset();
        text.visit((style, content) -> {
            for (int i = 0; i < content.length(); i++) {
                if (scanner.accept(content.charAt(i))) {
                    return Optional.of(Boolean.TRUE);
                }
            }
            return Optional.empty();
        }, Style.EMPTY);
        return scanner.found();
    }

    /** Per-thread Aho-Corasick scan state shared by the pre-checks (covers every rename rule). */
    private static final ThreadLocal<TermRenameRules.Scanner> SCANNER =
            ThreadLocal.withInitial(TermRenameRules::newScanner);


    /** Phrase-only rewrite used before wrapping. Single-word renames stay at draw time. */
    public static String rewritePhrasesString(String text) {
        if (text == null || text.length() < 3 || !isActive()) {
            return text;
        }
        if (!mightContainTermSkippingCodes(text)) {
            return text;
        }
        return TermRenameRules.rewritePhrases(text);
    }

    public static FormattedText rewritePhrasesFormattedText(FormattedText text) {
        if (text == null || !isActive()) {
            return text;
        }
        if (!formattedTextMightContainTerm(text)) {
            return text;
        }
        StringBuilder plain = new StringBuilder();
        List<Style> charStyles = new ArrayList<>();
        text.visit((style, content) -> {
            for (int i = 0; i < content.length(); i++) {
                plain.append(content.charAt(i));
                charStyles.add(style);
            }
            return Optional.empty();
        }, Style.EMPTY);
        String plainStr = plain.toString();
        List<TermRenameRules.TextEdit> edits = TermRenameRules.computeEdits(plainStr, true, true);
        if (edits.isEmpty()) {
            return text;
        }
        return buildRewrittenFormattedText(plainStr, charStyles, edits);
    }

    // ---- rebuilding styled text -----------------------------------------------------------

    private static FormattedText buildRewrittenFormattedText(
            String plainStr,
            List<Style> charStyles,
            List<TermRenameRules.TextEdit> edits
    ) {
        // Build styled runs with proportional style mapping across each edit.
        List<FormattedText> parts = new ArrayList<>();
        StringBuilder runBuf = new StringBuilder();
        Style runStyle = null;

        int cursor = 0;
        for (TermRenameRules.TextEdit edit : edits) {
            for (int i = cursor; i < edit.start(); i++) {
                Style s = charStyles.get(i);
                if (runStyle != null && !runStyle.equals(s)) {
                    parts.add(FormattedText.of(runBuf.toString(), runStyle));
                    runBuf.setLength(0);
                }
                runStyle = s;
                runBuf.append(plainStr.charAt(i));
            }
            String rep = edit.replacement();
            int origLen = edit.end() - edit.start();
            int repLen = rep.length();
            for (int j = 0; j < repLen; j++) {
                int mappedIdx = edit.start() + Math.min(origLen - 1, (j * origLen) / Math.max(1, repLen));
                Style s = charStyles.get(mappedIdx);
                if (runStyle != null && !runStyle.equals(s)) {
                    parts.add(FormattedText.of(runBuf.toString(), runStyle));
                    runBuf.setLength(0);
                }
                runStyle = s;
                runBuf.append(rep.charAt(j));
            }
            cursor = edit.end();
        }
        for (int i = cursor; i < plainStr.length(); i++) {
            Style s = charStyles.get(i);
            if (runStyle != null && !runStyle.equals(s)) {
                parts.add(FormattedText.of(runBuf.toString(), runStyle));
                runBuf.setLength(0);
            }
            runStyle = s;
            runBuf.append(plainStr.charAt(i));
        }
        if (runBuf.length() > 0) {
            parts.add(FormattedText.of(runBuf.toString(), runStyle != null ? runStyle : Style.EMPTY));
        }

        return FormattedText.composite(parts);
    }

    private static FormattedCharSequence buildRewrittenSequence(
            List<Integer> codePoints,
            List<Style> styles,
            List<Integer> charToCpIndex,
            List<TermRenameRules.TextEdit> edits
    ) {
        List<Integer> outCps = new ArrayList<>(codePoints.size() + 8);
        List<Style> outStyles = new ArrayList<>(styles.size() + 8);

        int cpCursor = 0;
        for (TermRenameRules.TextEdit edit : edits) {
            int editStartCp = charToCpIndex.get(edit.start());
            int editEndCp = charToCpIndex.get(edit.end() - 1) + 1;

            for (int i = cpCursor; i < editStartCp; i++) {
                outCps.add(codePoints.get(i));
                outStyles.add(styles.get(i));
            }

            String rep = edit.replacement();
            int origSpan = Math.max(1, editEndCp - editStartCp);
            int repLen = rep.length();
            for (int j = 0; j < repLen; j++) {
                int mappedCp = editStartCp + Math.min(origSpan - 1, (j * origSpan) / Math.max(1, repLen));
                outCps.add((int) rep.charAt(j));
                outStyles.add(styles.get(mappedCp));
            }
            cpCursor = editEndCp;
        }

        for (int i = cpCursor; i < codePoints.size(); i++) {
            outCps.add(codePoints.get(i));
            outStyles.add(styles.get(i));
        }

        final int[] finalCps = new int[outCps.size()];
        final Style[] finalStyles = outStyles.toArray(new Style[0]);
        for (int i = 0; i < finalCps.length; i++) {
            finalCps[i] = outCps.get(i);
        }

        return (FormattedCharSink sink) -> {
            for (int i = 0; i < finalCps.length; i++) {
                if (!sink.accept(i, finalStyles[i], finalCps[i])) {
                    return false;
                }
            }
            return true;
        };
    }
}
