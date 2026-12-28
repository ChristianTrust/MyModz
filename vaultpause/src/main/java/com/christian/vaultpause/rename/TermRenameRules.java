package com.christian.vaultpause.rename;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-Java replacement rules for Vault term renames.
 *
 * <p>Original rules:
 * <ul>
 *   <li>god / gods -&gt; angel / angels</li>
 *   <li>idol / idols -&gt; token / tokens</li>
 *   <li>altar / altars -&gt; nexus / nexuses</li>
 * </ul>
 * plus the approved extra renames (words, names, Nazar relics, and lore lines).
 *
 * <p>Matching: whole words only, case preserved, possessives kept, indefinite articles (a/an)
 * directly before a replaced word fixed, compound words such as Godaxe / Godsword skipped, and
 * known Botania phrases skipped. Multi-word phrases and lore lines are tried before single words
 * (longer / more specific first). Matching is a single left-to-right pass, so a rule is never
 * re-applied to another rule's output.
 *
 * <p>Performance: rules are looked up by the first word in hash maps, so each word costs a map
 * lookup rather than a scan over every rule. The pre-check is a single Aho-Corasick pass that
 * looks for any rule's first word as a substring.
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

    // ---- rule tables ----------------------------------------------------------------------

    private static final class WordRule {
        final String replacement;
        final boolean needsAn;
        /** Only match when the word starts with an uppercase letter (the Devotion modifier). */
        final boolean capitalisedOnly;

        WordRule(String replacement, boolean capitalisedOnly) {
            this.replacement = replacement;
            this.needsAn = startsWithVowelSound(replacement);
            this.capitalisedOnly = capitalisedOnly;
        }
    }

    private static final class PhraseRule {
        /** Folded pattern; single spaces match one or more whitespace characters. */
        final String pattern;
        final String[] words;
        final String replacement;
        final boolean needsAn;

        PhraseRule(String pattern, String replacement) {
            this.pattern = fold(pattern);
            this.words = this.pattern.split(" ");
            this.replacement = replacement;
            this.needsAn = startsWithVowelSound(replacement);
        }
    }

    private static final Map<String, WordRule> WORD_RULES = new HashMap<>();
    private static final Map<String, PhraseRule[]> PHRASE_RULES = new HashMap<>();
    private static final Precheck PRECHECK;

    static {
        // Existing rules
        word("god", "angel");
        word("gods", "angels");
        word("idol", "token");
        word("idols", "tokens");
        word("altar", "nexus");
        word("altars", "nexuses");

        // Approved extra words and names
        word("necromancy", "bone magic");
        word("necromancer", "bone mage");
        word("necromancers", "bone mages");
        word("necro", "bony");
        word("sorcery", "mana power");
        word("sorcerer", "mana mage");
        word("sorcerers", "mana mages");
        word("witchery", "magic flow");
        word("witch", "arcanist");
        word("witches", "arcanists");
        word("shamanic", "rallying");
        word("hexmark", "spitemark");
        word("grimoire", "spellbook");
        word("grimoires", "spellbooks");
        word("phylactery", "locket");
        word("phylacteries", "lockets");
        word("totem", "plinth");
        word("totems", "plinths");
        word("totemic", "plinthbound");
        word("effigy", "replica");
        word("effigies", "replicas");
        word("shrine", "storehouse");
        word("shrines", "storehouses");
        word("temple", "gallery");
        word("temples", "galleries");
        word("divine", "starbright");
        word("devil", "horned");
        word("devils", "horned");
        word("devilguise", "horned guise");
        word("demon", "horned");
        word("demons", "horned");
        word("demonic", "fiendish");
        word("smite", "thunderstrike");
        word("archon", "stormform");
        word("archons", "stormforms");
        WORD_RULES.put("devotion", new WordRule("commitment", true));

        // Nazar relic fragments (Turkish names; ASCII spellings accepted too)
        word("şer", "azure shard");
        word("kader", "sapphire shard");
        word("kısmet", "indigo shard");
        word("kismet", "indigo shard");
        word("nazarlık", "cerulean shard");
        word("nazarlik", "cerulean shard");

        // Approved phrases (longer / more specific phrases win over single words)
        List<PhraseRule> phrases = new ArrayList<>();
        phrases.add(new PhraseRule("army of the dead", "bone brigade"));
        phrases.add(new PhraseRule("book of shadows", "book of eventide"));
        phrases.add(new PhraseRule("covenant of blood", "blood bond"));
        phrases.add(new PhraseRule("crystal ball", "mana orb"));
        phrases.add(new PhraseRule("crystal balls", "mana orbs"));
        phrases.add(new PhraseRule("nazar boncuğu", "glass eye"));
        phrases.add(new PhraseRule("nazar boncugu", "glass eye"));
        phrases.add(new PhraseRule("kem göz", "cobalt shard"));
        phrases.add(new PhraseRule("kem goz", "cobalt shard"));
        phrases.add(new PhraseRule("it will protect you from the evil eye", "a trinket of blue glass"));
        phrases.add(new PhraseRule("the omniscient", "the perceptive"));
        phrases.add(new PhraseRule("neither good nor bad, they are;", "each with a charge of their own, they are;"));
        phrases.add(new PhraseRule("creation bends to our will.", "the ground yields to our charge."));
        phrases.add(new PhraseRule("cherish this mote of my might.", "take this share of strength."));
        phrases.add(new PhraseRule("harness my wrath to awaken the dormant.", "use this force to awaken the dormant."));
        phrases.add(new PhraseRule("choice and predestination", "choice and chance"));
        phrases.add(new PhraseRule("you become closer to the gods!", "you earn the angels' trust!"));

        Map<String, List<PhraseRule>> byFirst = new HashMap<>();
        for (PhraseRule p : phrases) {
            byFirst.computeIfAbsent(p.words[0], k -> new ArrayList<>()).add(p);
        }
        for (Map.Entry<String, List<PhraseRule>> e : byFirst.entrySet()) {
            List<PhraseRule> list = e.getValue();
            list.sort((a, b) -> Integer.compare(b.words.length, a.words.length));
            PHRASE_RULES.put(e.getKey(), list.toArray(new PhraseRule[0]));
        }

        Precheck pc = new Precheck();
        for (String w : WORD_RULES.keySet()) {
            pc.add(w);
        }
        for (PhraseRule p : phrases) {
            pc.add(p.words[0]);
        }
        pc.build();
        PRECHECK = pc;
    }

    private static void word(String word, String replacement) {
        WORD_RULES.put(fold(word), new WordRule(replacement, false));
    }

    private static boolean startsWithVowelSound(String replacement) {
        char c = Character.toLowerCase(replacement.charAt(0));
        return c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u';
    }

    // ---- pre-check ------------------------------------------------------------------------

    /** Aho-Corasick automaton over the folded first words of every rule. */
    private static final class Precheck {
        private final List<Map<Character, Integer>> next = new ArrayList<>();
        private final List<Boolean> hit = new ArrayList<>();
        private int[] fail;

        Precheck() {
            newNode();
        }

        private int newNode() {
            next.add(new HashMap<>());
            hit.add(Boolean.FALSE);
            return next.size() - 1;
        }

        void add(String pattern) {
            int node = 0;
            for (int i = 0; i < pattern.length(); i++) {
                char c = pattern.charAt(i);
                Integer n = next.get(node).get(c);
                if (n == null) {
                    n = newNode();
                    next.get(node).put(c, n);
                }
                node = n;
            }
            hit.set(node, Boolean.TRUE);
        }

        void build() {
            int size = next.size();
            fail = new int[size];
            int[] queue = new int[size];
            int head = 0;
            int tail = 0;
            for (int child : next.get(0).values()) {
                fail[child] = 0;
                queue[tail++] = child;
            }
            while (head < tail) {
                int u = queue[head++];
                for (Map.Entry<Character, Integer> e : next.get(u).entrySet()) {
                    char c = e.getKey();
                    int v = e.getValue();
                    int f = fail[u];
                    while (f != 0 && !next.get(f).containsKey(c)) {
                        f = fail[f];
                    }
                    Integer t = next.get(f).get(c);
                    fail[v] = (t != null && t != v) ? t : 0;
                    if (hit.get(fail[v])) {
                        hit.set(v, Boolean.TRUE);
                    }
                    queue[tail++] = v;
                }
            }
        }

        int step(int state, char raw) {
            char c = foldChar(raw);
            while (state != 0 && !next.get(state).containsKey(c)) {
                state = fail[state];
            }
            Integer n = next.get(state).get(c);
            return n == null ? 0 : n;
        }

        boolean hit(int state) {
            return hit.get(state);
        }
    }

    /** Streaming pre-check state for callers that see text piece by piece. Not thread-safe. */
    public static final class Scanner {
        private int state;
        private boolean found;

        public void reset() {
            state = 0;
            found = false;
        }

        /** Feeds one character; returns true once any rule's first word has been seen. */
        public boolean accept(char c) {
            if (found) {
                return true;
            }
            state = PRECHECK.step(state, c);
            if (PRECHECK.hit(state)) {
                found = true;
            }
            return found;
        }

        public boolean found() {
            return found;
        }
    }

    public static Scanner newScanner() {
        return new Scanner();
    }

    /**
     * Case-insensitive substring pre-check: true if the text might contain a renameable term.
     * May return true for text that ends up unchanged (for example "switch" contains "witch").
     */
    public static boolean mightContainTerm(CharSequence text) {
        int len = text.length();
        if (len < 3) {
            return false;
        }
        int state = 0;
        for (int i = 0; i < len; i++) {
            state = PRECHECK.step(state, text.charAt(i));
            if (PRECHECK.hit(state)) {
                return true;
            }
        }
        return false;
    }

    // ---- rewriting ------------------------------------------------------------------------

    /**
     * Rewrites a String, preserving any legacy section-sign formatting codes (including between an
     * article and a replaced word, and inside Botania denylisted phrases).
     */
    public static String rewrite(String text) {
        if (text == null || text.length() < 3) {
            return text;
        }
        if (text.indexOf('\u00A7') < 0) {
            if (!mightContainTerm(text)) {
                return text;
            }
            List<TextEdit> edits = computeEdits(text);
            if (edits.isEmpty()) {
                return text;
            }
            return applyPlainEdits(text, edits);
        }

        // Strip section-sign codes while mapping each plain-text char index back to its original index.
        int origLen = text.length();
        StringBuilder plain = new StringBuilder(origLen);
        int[] plainToOrig = new int[origLen];
        int plainLen = 0;
        for (int i = 0; i < origLen; i++) {
            char c = text.charAt(i);
            if (c == '\u00A7' && i + 1 < origLen) {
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

        // Splice each edit into the original string, keeping any section-sign codes between edits intact.
        StringBuilder out = new StringBuilder(origLen + 16);
        int origCursor = 0;
        for (TextEdit edit : edits) {
            int origStart = plainToOrig[edit.start()];
            int origEnd = plainToOrig[edit.end() - 1] + 1;
            out.append(text, origCursor, origStart);
            // Preserve any section-sign codes that happened to sit inside the replaced span itself.
            for (int k = origStart; k < origEnd; k++) {
                if (text.charAt(k) == '\u00A7' && k + 1 < origEnd) {
                    out.append('\u00A7').append(text.charAt(k + 1));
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
     * Computes non-overlapping, sorted edits on plain text (no section-sign codes).
     * Article edits (a &lt;-&gt; an) and word edits are emitted as separate edits so callers
     * rendering styled text keep each span's own Style intact.
     */
    public static List<TextEdit> computeEdits(String plainText) {
        if (plainText == null || plainText.length() < 3 || !mightContainTerm(plainText)) {
            return List.of();
        }
        int len = plainText.length();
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
            boolean startBoundary = wordStart == 0 || !isWordChar(plainText.charAt(wordStart - 1));
            if (!startBoundary) {
                continue;
            }
            String foldedWord = foldRange(plainText, wordStart, wordEnd);

            // 1. Multi-word phrases / lore lines starting at this word (longest first).
            PhraseRule[] candidates = PHRASE_RULES.get(foldedWord);
            if (candidates != null) {
                PhraseRule matched = null;
                int matchedEnd = -1;
                for (PhraseRule p : candidates) {
                    int end = matchPhrase(plainText, wordStart, p);
                    if (end > 0) {
                        matched = p;
                        matchedEnd = end;
                        break;
                    }
                }
                if (matched != null) {
                    if (edits == null) {
                        edits = new ArrayList<>(4);
                    }
                    TextEdit articleEdit = computeArticleEdit(plainText, wordStart, matched.needsAn);
                    if (articleEdit != null) {
                        edits.add(articleEdit);
                    }
                    String original = plainText.substring(wordStart, matchedEnd);
                    edits.add(new TextEdit(wordStart, matchedEnd, applyCasePhrase(original, matched.replacement)));
                    i = matchedEnd;
                    continue;
                }
            }

            // 2. Single-word rules.
            int wordLen = wordEnd - wordStart;
            if (wordLen < 3) {
                continue;
            }
            WordRule rule = WORD_RULES.get(foldedWord);
            if (rule == null) {
                continue;
            }
            if (rule.capitalisedOnly && !Character.isUpperCase(plainText.charAt(wordStart))) {
                continue;
            }
            boolean legacy = isLegacyTerm(foldedWord);
            if (legacy) {
                if (deniedSpans == null) {
                    deniedSpans = findDeniedSpans(plainText);
                }
                if (overlapsDenied(wordStart, wordEnd, deniedSpans)) {
                    continue;
                }
            }

            if (edits == null) {
                edits = new ArrayList<>(4);
            }
            TextEdit articleEdit = computeArticleEdit(plainText, wordStart, rule.needsAn);
            if (articleEdit != null) {
                edits.add(articleEdit);
            }
            String originalWord = plainText.substring(wordStart, wordEnd);
            edits.add(new TextEdit(wordStart, wordEnd, applyCaseWords(originalWord, rule.replacement)));
        }

        return edits == null ? List.of() : edits;
    }

    private static boolean isLegacyTerm(String foldedWord) {
        char c = foldedWord.charAt(0);
        return c == 'g' || c == 'i' || c == 'a';
    }

    /**
     * Tries to match a phrase at wordStart. Returns the end index (exclusive) on success, -1 otherwise.
     * Spaces in the pattern match one or more whitespace characters; everything else must match exactly
     * (after folding case). The match must end on a boundary.
     */
    private static int matchPhrase(String text, int wordStart, PhraseRule p) {
        String pattern = p.pattern;
        int ti = wordStart;
        int pi = 0;
        int len = text.length();
        while (pi < pattern.length()) {
            char pc = pattern.charAt(pi);
            if (pc == ' ') {
                if (ti >= len || !Character.isWhitespace(text.charAt(ti))) {
                    return -1;
                }
                while (ti < len && Character.isWhitespace(text.charAt(ti))) {
                    ti++;
                }
                pi++;
                continue;
            }
            if (ti >= len || foldChar(text.charAt(ti)) != pc) {
                return -1;
            }
            ti++;
            pi++;
        }
        char last = pattern.charAt(pattern.length() - 1);
        if (isWordChar(last) && ti < len && isWordChar(text.charAt(ti))) {
            return -1;
        }
        return ti;
    }

    private static TextEdit computeArticleEdit(String plainText, int wordStart, boolean needsAn) {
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
            if (artLen == 1 && foldChar(plainText.charAt(artStart)) == 'a') {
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
            if (artLen == 2 && foldChar(plainText.charAt(artStart)) == 'a' && foldChar(plainText.charAt(artStart + 1)) == 'n') {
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

    /**
     * Case for phrase replacements, whose stored form is sentence/title case:
     * all caps -> upper case; first letter capital -> stored form; otherwise -> lower case.
     */
    private static String applyCasePhrase(String original, String replacement) {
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
        if (sawLetter && allUpper && original.length() > 1) {
            return replacement.toUpperCase(Locale.ROOT);
        }
        int first = -1;
        for (int i = 0; i < original.length(); i++) {
            if (Character.isLetter(original.charAt(i))) {
                first = i;
                break;
            }
        }
        if (first >= 0 && Character.isUpperCase(original.charAt(first))) {
            if (capitalisedWords(original) >= 2) {
                // Title-style names such as "The Omniscient" -> "The Perceptive".
                return titleCaseWordsExceptSmall(replacement);
            }
            return Character.toUpperCase(replacement.charAt(0)) + replacement.substring(1);
        }
        return replacement.toLowerCase(Locale.ROOT);
    }

    /**
     * Like {@link #applyCase} but capitalises every word of a multi-word replacement when the
     * original word is capitalised ("Necromancy" -> "Bone Magic", "NECROMANCY" -> "BONE MAGIC").
     */
    private static String applyCaseWords(String original, String replacementLower) {
        String cased = applyCase(original, replacementLower);
        if (replacementLower.indexOf(' ') < 0 || !cased.equals(applyCase(original, replacementLower))) {
            return cased;
        }
        if (!original.isEmpty() && Character.isUpperCase(original.charAt(0)) && !isAllUpperLetters(original)) {
            return titleCaseWords(cased);
        }
        return cased;
    }

    private static boolean isAllUpperLetters(String text) {
        boolean sawLetter = false;
        for (int i = 0; i < text.length(); i++) {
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

    private static int capitalisedWords(String text) {
        int count = 0;
        boolean inWord = false;
        boolean wordCapital = false;
        for (int i = 0; i <= text.length(); i++) {
            boolean wc = i < text.length() && isWordChar(text.charAt(i));
            if (wc && !inWord) {
                inWord = true;
                wordCapital = Character.isUpperCase(text.charAt(i));
            } else if (!wc && inWord) {
                if (wordCapital) {
                    count++;
                }
                inWord = false;
            }
        }
        return count;
    }

    /** Title-cases each word except short connecting words ("of") that are not the first word. */
    private static String titleCaseWordsExceptSmall(String text) {
        String[] parts = text.split(" ", -1);
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            String w = parts[i];
            if (i > 0 && w.equals("of")) {
                sb.append(w);
            } else if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }

    private static String titleCaseWords(String text) {
        char[] chars = text.toCharArray();
        boolean inWord = false;
        for (int i = 0; i < chars.length; i++) {
            boolean wc = isWordChar(chars[i]);
            if (wc && !inWord) {
                chars[i] = Character.toUpperCase(chars[i]);
            }
            inWord = wc;
        }
        return new String(chars);
    }

    private static int[] findDeniedSpans(String text) {
        String lower = asciiLower(text);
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

    /** Per-character case folding that never changes length. */
    private static char foldChar(char c) {
        if (c >= 'A' && c <= 'Z') {
            return (char) (c + 32);
        }
        if (c < 0x80) {
            return c;
        }
        return Character.toLowerCase(c);
    }

    private static String fold(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            chars[i] = foldChar(chars[i]);
        }
        return new String(chars);
    }

    private static String foldRange(String text, int start, int end) {
        char[] chars = new char[end - start];
        for (int i = start; i < end; i++) {
            chars[i - start] = foldChar(text.charAt(i));
        }
        return new String(chars);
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
}
