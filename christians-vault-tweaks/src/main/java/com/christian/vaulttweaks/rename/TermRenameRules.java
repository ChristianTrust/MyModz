package com.christian.vaulttweaks.rename;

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

    private static final FoldedMap<WordRule> WORD_RULES = new FoldedMap<>();
    private static final FoldedMap<PhraseRule[]> PHRASE_RULES = new FoldedMap<>();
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
        word("grimoire", "folio");
        word("grimoires", "folios");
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
        word("devils", "fiends");
        word("devilguise", "horned guise");
        word("demon", "horned");
        word("demons", "fiends");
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
        // Vault god-challenge altar and its god-specific variants (same GodAltarBlock)
        phrases.add(new PhraseRule("god altar", "angel beacon"));
        phrases.add(new PhraseRule("god altars", "angel beacons"));
        phrases.add(new PhraseRule("idona altar", "idona beacon"));
        phrases.add(new PhraseRule("idona altars", "idona beacons"));
        phrases.add(new PhraseRule("idona's altar", "idona's beacon"));
        phrases.add(new PhraseRule("tenos altar", "tenos beacon"));
        phrases.add(new PhraseRule("tenos altars", "tenos beacons"));
        phrases.add(new PhraseRule("tenos's altar", "tenos's beacon"));
        phrases.add(new PhraseRule("velara altar", "velara beacon"));
        phrases.add(new PhraseRule("velara altars", "velara beacons"));
        phrases.add(new PhraseRule("velara's altar", "velara's beacon"));
        phrases.add(new PhraseRule("wendarr altar", "wendarr beacon"));
        phrases.add(new PhraseRule("wendarr altars", "wendarr beacons"));
        phrases.add(new PhraseRule("wendarr's altar", "wendarr's beacon"));
        // Exceptions: keep these phrases as written, so the single-word rules do not rename them.
        phrases.add(new PhraseRule("devil horns", "fiend horns"));
        phrases.add(new PhraseRule("witch hazel", "witch hazel"));
        phrases.add(new PhraseRule("to divine", "to divine"));

        // Further beacon forms. All end in "altar" or "altars", which anchors their pre-check.
        int originalPhraseCount = phrases.size();
        for (String suffix : new String[] {"", "s"}) {
            String altar = "altar" + suffix;
            String beacon = "beacon" + suffix;
            phrases.add(new PhraseRule("god's " + altar, "angel's " + beacon));
            phrases.add(new PhraseRule("gods' " + altar, "angels' " + beacon));
            phrases.add(new PhraseRule("gods " + altar, "angels " + beacon));
            for (String name : new String[] {"idona", "tenos", "velara", "wendarr"}) {
                // Longer named phrases win over the two-word "god altar".
                phrases.add(new PhraseRule(name + " god " + altar, name + " " + beacon));
                for (String owner : new String[] {name + "'s", name + "'"}) {
                    String phrase = owner + " " + altar;
                    if (!suffix.isEmpty() || owner.equals(name + "'")) {
                        phrases.add(new PhraseRule(phrase, owner + " " + beacon));
                    }
                    phrases.add(new PhraseRule(owner + " god " + altar, owner + " " + beacon));
                }
            }
        }

        Map<String, List<PhraseRule>> byFirst = new HashMap<>();
        for (PhraseRule p : phrases) {
            // The scanner looks up only the first word, without a possessive suffix such as 's.
            String first = p.words[0];
            int end = 0;
            while (end < first.length() && isWordChar(first.charAt(end))) {
                end++;
            }
            byFirst.computeIfAbsent(first.substring(0, end), k -> new ArrayList<>()).add(p);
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
        // Anchor each phrase on its most distinctive word so common words such as "it", "the",
        // "you", "book", "choice", and "army" do not make ordinary UI text pass the pre-check.
        String[] anchors = {
                "dead", "shadows", "covenant", "ball", "balls",
                "boncuğu", "boncugu", "göz", "goz", "evil",
                "omniscient", "neither", "bends", "cherish", "dormant",
                "predestination", "closer",
                "altar", "altars", "altar", "altars", "altar", "altar", "altars", "altar", "altar", "altars", "altar", "altar", "altars", "altar",
                "horns", "hazel", "divine"
        };
        if (anchors.length != originalPhraseCount) {
            throw new IllegalStateException("phrase pre-check anchors out of sync");
        }
        for (int a = 0; a < phrases.size(); a++) {
            String[] words = phrases.get(a).words;
            String anchor = fold(a < anchors.length ? anchors[a] : words[words.length - 1]);
            if (!containsWord(phrases.get(a).pattern, anchor)) {
                throw new IllegalStateException("pre-check anchor is not a word of its phrase");
            }
            pc.add(anchor);
        }
        pc.build();
        PRECHECK = pc;
    }

    private static void word(String word, String replacement) {
        WORD_RULES.put(fold(word), new WordRule(replacement, false));
    }

    private static boolean containsWord(String pattern, String word) {
        int idx = pattern.indexOf(word);
        while (idx >= 0) {
            int end = idx + word.length();
            boolean startOk = idx == 0 || !isWordChar(pattern.charAt(idx - 1));
            boolean endOk = end == pattern.length() || !isWordChar(pattern.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            idx = pattern.indexOf(word, idx + 1);
        }
        return false;
    }

    private static boolean startsWithVowelSound(String replacement) {
        char c = Character.toLowerCase(replacement.charAt(0));
        return c == 'a' || c == 'e' || c == 'i' || c == 'o' || c == 'u';
    }

    // ---- pre-check ------------------------------------------------------------------------

    /**
     * Aho-Corasick automaton. Built with temporary maps, then compiled into a dense transition
     * table: {@code ascii[state * 128 + c]} for ASCII, plus a small per-state list of non-ASCII
     * edges. A non-ASCII character that no pattern uses always returns to the root.
     */
    private static final class Precheck {
        private final List<Map<Character, Integer>> buildNext = new ArrayList<>();
        private final List<Boolean> buildHit = new ArrayList<>();
        private int[] ascii = new int[0];
        private char[][] extraChars = new char[0][];
        private int[][] extraNext = new int[0][];
        private boolean[] hit = new boolean[0];

        Precheck() {
            newNode();
        }

        private int newNode() {
            buildNext.add(new HashMap<>());
            buildHit.add(Boolean.FALSE);
            return buildNext.size() - 1;
        }

        void add(String pattern) {
            int node = 0;
            for (int i = 0; i < pattern.length(); i++) {
                char c = pattern.charAt(i);
                Integer n = buildNext.get(node).get(c);
                if (n == null) {
                    n = newNode();
                    buildNext.get(node).put(c, n);
                }
                node = n;
            }
            buildHit.set(node, Boolean.TRUE);
        }

        void build() {
            int size = buildNext.size();
            int[] fail = new int[size];
            boolean[] out = new boolean[size];
            for (int i = 0; i < size; i++) {
                out[i] = buildHit.get(i);
            }
            int[] queue = new int[size];
            int head = 0;
            int tail = 0;
            for (int child : buildNext.get(0).values()) {
                fail[child] = 0;
                queue[tail++] = child;
            }
            while (head < tail) {
                int u = queue[head++];
                for (Map.Entry<Character, Integer> e : buildNext.get(u).entrySet()) {
                    char c = e.getKey();
                    int v = e.getValue();
                    int f = fail[u];
                    while (f != 0 && !buildNext.get(f).containsKey(c)) {
                        f = fail[f];
                    }
                    Integer ft = buildNext.get(f).get(c);
                    fail[v] = (ft != null && ft != v) ? ft : 0;
                    if (out[fail[v]]) {
                        out[v] = true;
                    }
                    queue[tail++] = v;
                }
            }

            // Compile full transitions (goto plus failure) so matching never walks failure links.
            int[][] delta = new int[size][];
            java.util.LinkedHashSet<Character> extras = new java.util.LinkedHashSet<>();
            for (Map<Character, Integer> edges : buildNext) {
                for (char c : edges.keySet()) {
                    if (c >= 128) {
                        extras.add(c);
                    }
                }
            }
            char[] extraAlphabet = new char[extras.size()];
            int ei = 0;
            for (char c : extras) {
                extraAlphabet[ei++] = c;
            }
            for (int s = 0; s < size; s++) {
                delta[s] = new int[128 + extraAlphabet.length];
            }
            // BFS order ensures failure state transitions are already compiled.
            int[] order = new int[size];
            int n = 0;
            order[n++] = 0;
            head = 0;
            // reuse queue contents? rebuild BFS from root using goto edges
            int[] bfs = new int[size];
            int bh = 0;
            int bt = 0;
            bfs[bt++] = 0;
            n = 0;
            while (bh < bt) {
                int u = bfs[bh++];
                order[n++] = u;
                for (int child : buildNext.get(u).values()) {
                    bfs[bt++] = child;
                }
            }
            for (int oi = 0; oi < n; oi++) {
                int s = order[oi];
                for (int c = 0; c < 128; c++) {
                    delta[s][c] = transition(s, (char) c, fail);
                }
                for (int k = 0; k < extraAlphabet.length; k++) {
                    delta[s][128 + k] = transition(s, extraAlphabet[k], fail);
                }
            }

            ascii = new int[size * 128];
            extraChars = new char[size][];
            extraNext = new int[size][];
            hit = out;
            for (int s = 0; s < size; s++) {
                System.arraycopy(delta[s], 0, ascii, s * 128, 128);
                int count = 0;
                for (int k = 0; k < extraAlphabet.length; k++) {
                    if (delta[s][128 + k] != 0) {
                        count++;
                    }
                }
                extraChars[s] = new char[count];
                extraNext[s] = new int[count];
                int w = 0;
                for (int k = 0; k < extraAlphabet.length; k++) {
                    int target = delta[s][128 + k];
                    if (target != 0) {
                        extraChars[s][w] = extraAlphabet[k];
                        extraNext[s][w] = target;
                        w++;
                    }
                }
            }
            buildNext.clear();
            buildHit.clear();
        }

        private int transition(int state, char c, int[] fail) {
            int s = state;
            while (true) {
                Integer n = buildNext.get(s).get(c);
                if (n != null) {
                    return n;
                }
                if (s == 0) {
                    return 0;
                }
                s = fail[s];
            }
        }

        int step(int state, char raw) {
            char c = foldChar(raw);
            if (c < 128) {
                return ascii[(state << 7) + c];
            }
            char[] chars = extraChars[state];
            for (int i = 0; i < chars.length; i++) {
                if (chars[i] == c) {
                    return extraNext[state][i];
                }
            }
            return 0;
        }

        boolean hit(int state) {
            return hit[state];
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
        return rewrite(text, true);
    }

    /**
     * @param englishClient false skips the Kader shard rule, so other languages such as Dutch
     *                      "kader" are left unchanged.
     */
    public static String rewrite(String text, boolean englishClient) {
        return rewriteInternal(text, englishClient, false);
    }

    /** Rewrites only multi-word phrases, for use before line wrapping. */
    public static String rewritePhrases(String text) {
        return rewriteInternal(text, true, true);
    }

    private static String rewriteInternal(String text, boolean englishClient, boolean phrasesOnly) {
        if (text == null || text.length() < 3) {
            return text;
        }
        if (text.indexOf('\u00A7') < 0) {
            if (!mightContainTerm(text)) {
                return text;
            }
            List<TextEdit> edits = computeEdits(text, englishClient, phrasesOnly);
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
        List<TextEdit> edits = computeEdits(plain.toString(), englishClient, phrasesOnly);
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
        return computeEdits(plainText, true, false);
    }

    public static List<TextEdit> computeEdits(String plainText, boolean englishClient, boolean phrasesOnly) {
        if (plainText == null || plainText.length() < 3 || !mightContainTerm(plainText)) {
            return List.of();
        }
        int len = plainText.length();
        int[] deniedSpans = null; // lazy-initialized pairs [start0, end0, start1, end1, ...]

        List<TextEdit> edits = null;
        // End of an already inspected token that is ordinary text; avoids rescanning it.
        int ordinaryTokenEnd = 0;
        int protectedStart = -1;
        int protectedEnd = -1;
        int i = 0;
        while (i < len) {
            char current = plainText.charAt(i);
            if (!isWordChar(current)) {
                // Patchouli commands: $( ... ), up to the first closing parenthesis.
                if (current == '$' && i + 1 < len && plainText.charAt(i + 1) == '(') {
                    int close = plainText.indexOf(')', i + 2);
                    protectedStart = i;
                    // An unterminated command (for example a cut-off line) protects the rest of the text.
                    i = close < 0 ? len : close + 1;
                    protectedEnd = i;
                    continue;
                }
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
            if (wordStart >= ordinaryTokenEnd) {
                boolean extendsBack = wordStart > 0 && isIdentifierChar(plainText.charAt(wordStart - 1));
                boolean extendsForward = wordEnd < len && isIdentifierChar(plainText.charAt(wordEnd));
                if (extendsBack || extendsForward) {
                    int tokenStart = wordStart;
                    while (tokenStart > 0 && isIdentifierChar(plainText.charAt(tokenStart - 1))) {
                        tokenStart--;
                    }
                    int tokenEnd = identifierEnd(plainText, wordEnd);
                    if (isProtectedIdentifier(plainText, tokenStart, tokenEnd)) {
                        protectedStart = tokenStart;
                        protectedEnd = tokenEnd;
                        i = tokenEnd;
                        continue;
                    }
                    ordinaryTokenEnd = tokenEnd;
                }
            }
            // 1. Multi-word phrases / lore lines starting at this word (longest first).
            PhraseRule[] candidates = PHRASE_RULES.get(plainText, wordStart, wordEnd);
            if (candidates != null) {
                PhraseRule matched = null;
                int matchedEnd = -1;
                for (PhraseRule p : candidates) {
                    int end = matchPhrase(plainText, wordStart, p);
                    if (end > 0 && endsInProtectedIdentifier(plainText, wordStart, end)) {
                        end = -1;
                    }
                    if (end > 0) {
                        matched = p;
                        matchedEnd = end;
                        break;
                    }
                }
                if (matched != null) {
                    // Identity exceptions ("witch hazel", "to divine") are consumed so the
                    // single-word rules do not rename them, but they emit no edit.
                    if (!matched.pattern.equals(matched.replacement)) {
                        if (edits == null) {
                            edits = new ArrayList<>(4);
                        }
                        TextEdit articleEdit = computeArticleEdit(plainText, wordStart, matched.needsAn);
                        if (articleEdit != null && !overlapsProtected(articleEdit, protectedStart, protectedEnd)) {
                            edits.add(articleEdit);
                        }
                        String original = plainText.substring(wordStart, matchedEnd);
                        String replacement = applyCasePhrase(original, matched.replacement);
                        if (matched.replacement.indexOf('\'') >= 0 && original.indexOf('\u2019') >= 0) {
                            replacement = replacement.replace('\'', '\u2019');
                        }
                        edits.add(new TextEdit(wordStart, matchedEnd, replacement));
                    }
                    i = matchedEnd;
                    continue;
                }
            }

            // 2. Single-word rules.
            if (phrasesOnly) {
                continue;
            }
            int wordLen = wordEnd - wordStart;
            if (wordLen < 3) {
                continue;
            }
            WordRule rule = WORD_RULES.get(plainText, wordStart, wordEnd);
            if (rule == null) {
                continue;
            }
            if (!englishClient && foldedEquals(plainText, wordStart, wordEnd, "kader")) {
                continue;
            }
            if (rule.capitalisedOnly && !Character.isUpperCase(plainText.charAt(wordStart))) {
                continue;
            }
            boolean legacy = isLegacyTerm(foldChar(plainText.charAt(wordStart)));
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
            if (articleEdit != null && !overlapsProtected(articleEdit, protectedStart, protectedEnd)) {
                edits.add(articleEdit);
            }
            String originalWord = plainText.substring(wordStart, wordEnd);
            edits.add(new TextEdit(wordStart, wordEnd, applyCaseWords(originalWord, rule.replacement)));
        }

        return edits == null ? List.of() : edits;
    }


    private static boolean foldedEquals(String text, int start, int end, String folded) {
        if (end - start != folded.length()) {
            return false;
        }
        for (int i = 0; i < folded.length(); i++) {
            if (foldChar(text.charAt(start + i)) != folded.charAt(i)) {
                return false;
            }
        }
        return true;
    }

    /** Characters that can occur together in a resource location, path, or URL. */
    private static boolean isIdentifierChar(char c) {
        if (isWordChar(c)) {
            return true;
        }
        switch (c) {
            case '-': case '.': case '/': case '\\': case ':': case '#':
            case '?': case '=': case '&': case '%': case '+': case '~': case '@':
                return true;
            default:
                return false;
        }
    }

    private static int identifierEnd(String text, int from) {
        int end = from;
        while (end < text.length() && isIdentifierChar(text.charAt(end))) {
            end++;
        }
        return end;
    }

    /**
     * A slash or backslash marks a path. A colon marks a resource location only when it joins
     * what follows; a trailing colon such as "Totem:" or "Totem: Wrath" is ordinary punctuation.
     */
    private static boolean isProtectedIdentifier(String text, int start, int end) {
        for (int k = start; k < end; k++) {
            char c = text.charAt(k);
            if (c == '/' || c == '\\') {
                return true;
            }
            if (c == ':' && k + 1 < end) {
                char n = text.charAt(k + 1);
                if (isWordChar(n) || n == '/' || n == '\\' || n == ':' || n == '#' || n == '-') {
                    return true;
                }
            }
        }
        return false;
    }

    /** A phrase such as "God Altar" must not match the beginning of "God Altar/path" or "God Altar:path". */
    private static boolean endsInProtectedIdentifier(String text, int wordStart, int end) {
        int last = end - 1;
        if (last < wordStart || !isIdentifierChar(text.charAt(last))) {
            return false;
        }
        boolean continues = end < text.length() && isIdentifierChar(text.charAt(end));
        // Only the final token can be an identifier here: the phrase's starting token was
        // already checked, and phrases contain no slashes or colons.
        int start = last;
        if (!continues && isWordChar(text.charAt(last))) {
            // The phrase ends at the end of its last word. Check only if that word is
            // preceded within the same token by identifier punctuation.
            while (start > wordStart && isWordChar(text.charAt(start - 1))) {
                start--;
            }
            if (start == wordStart || !isIdentifierChar(text.charAt(start - 1))) {
                return false;
            }
        }
        while (start > 0 && isIdentifierChar(text.charAt(start - 1))) {
            start--;
        }
        int tokenEnd = identifierEnd(text, end);
        return isProtectedIdentifier(text, start, tokenEnd);
    }

    private static boolean overlapsProtected(TextEdit edit, int start, int end) {
        return start >= 0 && edit.start() < end && edit.end() > start;
    }

    private static boolean isLegacyTerm(char foldedFirst) {
        return foldedFirst == 'g' || foldedFirst == 'i' || foldedFirst == 'a';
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
            if (ti >= len) {
                return -1;
            }
            char tc = text.charAt(ti);
            if (foldChar(tc) != pc && !(pc == '\'' && tc == '\u2019')) {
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
        if (lower.indexOf('\u2019') >= 0) {
            // Same length, so the resulting span indices remain valid.
            lower = lower.replace('\u2019', '\'');
        }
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


    /**
     * Lookup table keyed by folded strings. A query is a slice of the source text, folded per
     * character while hashing and comparing, so matching a word does not allocate a folded copy.
     */
    private static final class FoldedMap<V> {
        private String[] keys = new String[64];
        private Object[] values = new Object[64];
        private int mask = 63;
        private int size;

        void put(String foldedKey, V value) {
            if ((size + 1) * 2 > keys.length) {
                grow();
            }
            insert(foldedKey, value);
        }

        @SuppressWarnings("unchecked")
        V get(String text, int start, int end) {
            int h = 0;
            for (int i = start; i < end; i++) {
                h = 31 * h + foldChar(text.charAt(i));
            }
            int slot = mix(h) & mask;
            while (keys[slot] != null) {
                if (equalsFolded(keys[slot], text, start, end)) {
                    return (V) values[slot];
                }
                slot = (slot + 1) & mask;
            }
            return null;
        }

        java.util.Set<String> keySet() {
            java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
            for (String k : keys) {
                if (k != null) {
                    out.add(k);
                }
            }
            return out;
        }

        private void insert(String key, Object value) {
            int slot = mix(key.hashCode()) & mask;
            while (keys[slot] != null) {
                if (keys[slot].equals(key)) {
                    values[slot] = value;
                    return;
                }
                slot = (slot + 1) & mask;
            }
            keys[slot] = key;
            values[slot] = value;
            size++;
        }

        private void grow() {
            String[] oldKeys = keys;
            Object[] oldValues = values;
            keys = new String[oldKeys.length * 2];
            values = new Object[oldValues.length * 2];
            mask = keys.length - 1;
            size = 0;
            for (int i = 0; i < oldKeys.length; i++) {
                if (oldKeys[i] != null) {
                    insert(oldKeys[i], oldValues[i]);
                }
            }
        }

        private static int mix(int h) {
            h ^= (h >>> 16);
            return h;
        }

        private static boolean equalsFolded(String key, String text, int start, int end) {
            if (key.length() != end - start) {
                return false;
            }
            for (int i = 0; i < key.length(); i++) {
                if (key.charAt(i) != foldChar(text.charAt(start + i))) {
                    return false;
                }
            }
            return true;
        }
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
