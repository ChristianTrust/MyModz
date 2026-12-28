package com.christian.vaultpause.rename;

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
 * Skips rewriting while rendering inside text-input widgets and caches recent rewrites
 * in bounded maps so draw-time overhead stays negligible.
 */
public final class TermRenamer {
    private static final int MAX_CACHE_ENTRIES = 512;

    private static final ThreadLocal<Integer> SUPPRESS_DEPTH = ThreadLocal.withInitial(() -> 0);

    private static final Map<String, String> STRING_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            }
    );

    private static final Map<FormattedCharSequence, FormattedCharSequence> SEQUENCE_CACHE =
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

    public static String rewriteString(String text) {
        if (text == null || text.length() < 3 || !isActive()) {
            return text;
        }
        String cached = STRING_CACHE.get(text);
        if (cached != null) {
            return cached;
        }
        String rewritten = TermRenameRules.rewrite(text);
        STRING_CACHE.put(text, rewritten);
        return rewritten;
    }

    public static FormattedCharSequence rewriteSequence(FormattedCharSequence sequence) {
        if (sequence == null || !isActive()) {
            return sequence;
        }
        FormattedCharSequence cached = SEQUENCE_CACHE.get(sequence);
        if (cached != null) {
            return cached;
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
        if (plain.length() >= 3 && TermRenameRules.mightContainTerm(plain)) {
            List<TermRenameRules.TextEdit> edits = TermRenameRules.computeEdits(plain.toString());
            if (!edits.isEmpty()) {
                result = buildRewrittenSequence(codePoints, styles, charToCpIndex, edits);
            }
        }

        synchronized (SEQUENCE_CACHE) {
            if (SEQUENCE_CACHE.size() >= MAX_CACHE_ENTRIES) {
                SEQUENCE_CACHE.clear();
            }
            SEQUENCE_CACHE.put(sequence, result);
        }
        return result;
    }

    public static FormattedText rewriteFormattedText(FormattedText text) {
        if (text == null || !isActive()) {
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

        if (plain.length() < 3 || !TermRenameRules.mightContainTerm(plain)) {
            return text;
        }

        String plainStr = plain.toString();
        List<TermRenameRules.TextEdit> edits = TermRenameRules.computeEdits(plainStr);
        if (edits.isEmpty()) {
            return text;
        }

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
