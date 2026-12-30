import com.christian.vaulttweaks.rename.TermRenameRules;

/**
 * Standalone plain-Java check of the Vault term replacement rules.
 * Not part of the mod sources, so it is never packaged into the jar.
 *
 * Run from the christians-vault-tweaks folder (after ./gradlew classes, or compile the rules directly):
 *   javac -d /tmp/rename-check src/main/java/com/christian/vaulttweaks/rename/TermRenameRules.java tools/TermRenameRulesCheck.java
 *   java -cp /tmp/rename-check TermRenameRulesCheck
 */
public final class TermRenameRulesCheck {
    private static int checks = 0;
    private static int failed = 0;

    private static void check(String input, String expected) {
        checks++;
        String actual = TermRenameRules.rewrite(input);
        if (expected == null ? actual != null : !expected.equals(actual)) {
            failed++;
            System.out.println("FAIL: [" + show(input) + "] -> [" + show(actual) + "] (expected [" + show(expected) + "])");
        }
    }

    private static void checkTrue(String label, boolean condition) {
        checks++;
        if (!condition) {
            failed++;
            System.out.println("FAIL: " + label);
        }
    }

    private static void checkPhrase(String input, String expected) {
        check(input, expected);
        checkTrue("pre-check " + input, TermRenameRules.mightContainTerm(input));
        String phrases = TermRenameRules.rewritePhrases(input);
        checkTrue("phrase-only [" + input + "] -> [" + phrases + "]", expected.equals(phrases));
    }

    private static String show(String s) {
        return s == null ? "null" : s.replace("\u00A7", "<S>");
    }

    public static void main(String[] args) {
        // Whole words, plurals, case
        check("Vault God", "Vault Angel");
        check("Vault Gods", "Vault Angels");
        check("VAULT GOD", "VAULT ANGEL");
        check("VAULT GODS", "VAULT ANGELS");
        check("vault god", "vault angel");
        check("Idol of Benevolence", "Token of Benevolence");
        check("Vault Idols", "Vault Tokens");
        check("IDOL", "TOKEN");
        check("IDOLS", "TOKENS");
        check("Vault Altar", "Vault Nexus");
        check("Vault Altars", "Vault Nexuses");
        check("ALTAR", "NEXUS");
        check("ALTARS", "NEXUSES");
        check("God Altar", "Angel Beacon");
        check("gOd", "angel");

        // Possessives
        check("God's Blessing", "Angel's Blessing");
        check("god's favor", "angel's favor");
        check("GOD'S WRATH", "ANGEL'S WRATH");
        check("Gods' Favors", "Angels' Favors");
        check("Altar's Flame", "Nexus's Flame");
        check("Idol's Power", "Token's Power");

        // Articles directly before a replaced word
        check("a god", "an angel");
        check("A God", "An Angel");
        check("A GOD", "AN ANGEL");
        check("an idol", "a token");
        check("An Idol", "A Token");
        check("AN IDOL", "A TOKEN");
        check("an altar", "a nexus");
        check("An Altar", "A Nexus");
        check("AN ALTAR", "A NEXUS");
        check("Find an altar and a god.", "Find a nexus and an angel.");
        check("a Vault God", "a Vault Angel");
        check("A Vault Idol", "A Vault Token");
        check("a Vault Altar", "a Vault Nexus");

        // Legacy section-sign formatting codes
        check("a \u00A76God", "an \u00A76Angel");
        check("an \u00A7eAltar", "a \u00A7eNexus");
        check("\u00A75Runic Altar", "\u00A75Runic Altar");
        check("\u00A75Runic \u00A7dAltar", "\u00A75Runic \u00A7dAltar");
        // Codes inside a replaced word are kept, placed before the replacement word.
        check("Vault \u00A7bAl\u00A7ctar", "Vault \u00A7b\u00A7cNexus");

        // Compound words untouched
        check("Godaxe", "Godaxe");
        check("Godsword", "Godsword");
        check("godaxe", "godaxe");
        check("godsword", "godsword");
        check("Idolize", "Idolize");
        check("Altarstone", "Altarstone");
        check("god_altar", "god_altar");

        // Botania denylist untouched
        check("Runic Altar", "Runic Altar");
        check("Runic Altars", "Runic Altars");
        check("runic altar", "runic altar");
        check("The Runic Altar can craft runes.", "The Runic Altar can craft runes.");
        check("Altar Can Craft", "Altar Can Craft");
        check("Drop items upon the altar.", "Drop items upon the altar.");
        check("Point a Mana Spreader with a supply of Mana at the altar, and let the Mana flow.",
                "Point a Mana Spreader with a supply of Mana at the altar, and let the Mana flow.");
        check("The altar has received mana.", "The altar has received mana.");
        check("The altar is accepting items.", "The altar is accepting items.");
        check("Cast hexes on their altars.", "Cast hexes on their altars.");
        check("Realm of the Gods", "Realm of the Gods");
        check("He says that the gods are watching.", "He says that the gods are watching.");
        check("We don't need gods here.", "We don't need gods here.");
        check("A god-slaying blade", "A god-slaying blade");
        check("Functioning as an altar for runes", "Functioning as an altar for runes");
        check("Gift from the Gods", "Gift from the Gods");
        check("Thunder God", "Thunder God");
        check("Trickster God", "Trickster God");
        check("Father God", "Father God");

        // Vault uses "at the altar" too, so those Vault texts must be renamed
        check("At the altar, choose how much Fury to feed the boss.", "At the nexus, choose how much Fury to feed the boss.");
        check("Bricked it at the altar? I know a **guy**", "Bricked it at the nexus? I know a **guy**");
        check("Bad day at the altar? I know a guy.", "Bad day at the nexus? I know a guy.");

        // Mixed Botania + Vault in one string
        check("Runic Altar vs Vault Altar", "Runic Altar vs Vault Nexus");
        check("Mana at the altar and an altar", "Mana at the altar and a nexus");

        // JEI lowercase display names
        check("vault altar", "vault nexus");
        check("god altar", "angel beacon");
        check("idol of benevolence", "token of benevolence");

        // Unicode whose Locale.ROOT lowercase changes length (U+0130) must not misalign indices
        check("\u0130 altar", "\u0130 nexus");
        check("\u0130\u0130\u0130 a god \u0130", "\u0130\u0130\u0130 an angel \u0130");
        check("\u0130 Runic Altar \u0130 Altar", "\u0130 Runic Altar \u0130 Nexus");
        check("Altar \uD83D\uDE00 Idol", "Nexus \uD83D\uDE00 Token");

        // Unrelated / edge input
        check("Hello world!", "Hello world!");
        check("", "");
        check(null, null);

        // Pre-check
        checkTrue("mightContainTerm god", TermRenameRules.mightContainTerm("a GOD"));
        checkTrue("mightContainTerm altar", TermRenameRules.mightContainTerm("Altars"));
        checkTrue("mightContainTerm idol", TermRenameRules.mightContainTerm("idol"));
        checkTrue("mightContainTerm none", !TermRenameRules.mightContainTerm("Diamond Sword"));

        // Idempotence
        String once = TermRenameRules.rewrite("Complete an altar for a god to earn an idol.");
        check(once, "Complete a nexus for an angel to earn a token.");
        check(TermRenameRules.rewrite(once), once);

        // ---- Approved extra renames -------------------------------------------------------
        // Words and names, plurals, case, possessives
        check("Necromancy", "Bone Magic");
        check("Necromancy: Archer", "Bone Magic: Archer");
        check("NECROMANCY", "BONE MAGIC");
        check("necromancy", "bone magic");
        check(" the Necromancer", " the Bone Mage");
        check("Necromancers", "Bone Mages");
        check("Necro ", "Bony ");
        check("Necrotic", "Necrotic");
        check("Sorcery", "Mana Power");
        check(" the Sorcerer", " the Mana Mage");
        check("Witchery", "Magic Flow");
        check("Deep Dark Witch", "Deep Dark Arcanist");
        check("Witch Dungeon Door", "Arcanist Dungeon Door");
        check("Witches", "Arcanists");
        check("Witch's Food Cake", "Arcanist's Food Cake");
        check("Witchskall", "Witchskall");
        check("Switch", "Switch");
        check("Shamanic", "Rallying");
        check("Hexmark", "Spitemark");
        check("Grimoire", "Folio");
        check("Grimoires", "Folios");
        check("Phylactery", "Locket");
        check("Totem: Wrath", "Plinth: Wrath");
        check("Particles coming out of Vault Totems.", "Particles coming out of Vault Plinths.");
        check("Totemic", "Plinthbound");
        check("Vessel Effigy", "Vessel Replica");
        check("Vessel rematches and Effigies", "Vessel rematches and Replicas");
        check("Material Shrine", "Material Storehouse");
        check("Material Shrines", "Material Storehouses");
        check("Shrine of the Arcane", "Storehouse of the Arcane");
        check("Temple Inscription", "Gallery Inscription");
        check("Divine Altar", "Starbright Nexus");
        check("Divine Herald", "Starbright Herald");
        check("Divine ", "Starbright ");
        check("Devil", "Horned");
        check("Devilguise", "Horned Guise");
        check("Grim Shield (Demon)", "Grim Shield (Horned)");
        check("Demonic ", "Fiendish ");
        check("Smite: Archon", "Thunderstrike: Stormform");
        check("Smite", "Thunderstrike");
        check("Archon: Burnt Out", "Stormform: Burnt Out");

        // Phrases
        check("Army of the Dead", "Bone Brigade");
        check("ARMY OF THE DEAD", "BONE BRIGADE");
        check("Book of Shadows", "Book of Eventide");
        check("Title: Tracker + Book of Shadows", "Title: Tracker + Book of Eventide");
        check("Covenant of Blood", "Blood Bond");
        check("Crystal Ball", "Mana Orb");
        check("Army of the Undead", "Army of the Undead");

        // Articles before new replacements
        check("a witch", "an arcanist");
        check("an effigy", "a replica");
        check("an archon", "a stormform");
        check("a crystal ball", "a mana orb");

        // Devotion: modifier only
        check("Devotion", "Commitment");
        check("DEVOTION", "COMMITMENT");
        check("1x Devotion", "1x Commitment");
        check("Woven with devotion, its embrace strengthens the body", "Woven with devotion, its embrace strengthens the body");
        check(" the Devoted", " the Devoted");
        check("Devote yourself in the art of looting!", "Devote yourself in the art of looting!");

        // Nazar relics
        check("Nazar Boncu\u011fu", "Glass Eye");
        check("Nazar Boncugu", "Glass Eye");
        check("\u015eer", "Azure Shard");
        check("Kem G\u00f6z", "Cobalt Shard");
        check("Kader", "Sapphire Shard");
        check("K\u0131smet", "Indigo Shard");
        check("Nazarl\u0131k", "Cerulean Shard");
        check("It will protect you from the evil eye", "A trinket of blue glass");
        check("Kader's", "Sapphire Shard's");

        // Lore lines
        check("The Omniscient", "The Perceptive");
        check("[Vault God] Tenos, The Omniscient", "[Vault Angel] Tenos, The Perceptive");
        check("Neither good nor bad, they are;", "Each with a charge of their own, they are;");
        check("The Gods are neither good nor bad, and you can make the choice to fully ignore them.",
                "The Angels are neither good nor bad, and you can make the choice to fully ignore them.");
        check("Creation bends to our will.", "The ground yields to our charge.");
        check("Cherish this mote of my might.", "Take this share of strength.");
        check("Harness my wrath to awaken the dormant.", "Use this force to awaken the dormant.");
        check("Tread lightly on the line between choice and predestination.", "Tread lightly on the line between choice and chance.");
        check("You become closer to the gods!", "You earn the angels' trust!");
        check("You become closer to the gods!\nGives you a ", "You earn the angels' trust!\nGives you a ");

        // Leave-unchanged list
        for (String s : new String[] {"Seal of the Prophet", "Timekeeper Priest", "Trinity", "The Vessel", "Hellcow",
                "Hell Duck", "Hellboy", "Wrath of Heaven", " the Damned", "Infernal ", "The Watchers", "Druid",
                "Vault Sigil", "Martyrs", "One coin pile, one prayer.", "Legendaries are sacred, ja?",
                "Beginner's Grace", "Spirit Extractor", "Soul Shard", "Cursed Soul Shard", "Godaxe", "Godsword"}) {
            check(s, s);
        }

        // No re-application of a rule to another rule's output
        check("Bone Magic", "Bone Magic");
        check(TermRenameRules.rewrite("Necromancy and Army of the Dead"), "Bone Magic and Bone Brigade");
        check(TermRenameRules.rewrite("Vessel Effigy"), "Vessel Replica");

        // Pre-check covers new rules
        checkTrue("mightContainTerm witch", TermRenameRules.mightContainTerm("Deep Dark Witch"));
        checkTrue("mightContainTerm totem", TermRenameRules.mightContainTerm("totems"));
        checkTrue("mightContainTerm ser", TermRenameRules.mightContainTerm("\u015eer"));

        // Pre-check should ignore ordinary UI text that only contains common phrase words.
        checkTrue("precheck ordinary item text", !TermRenameRules.mightContainTerm("Item with an ability"));
        checkTrue("precheck ordinary book text", !TermRenameRules.mightContainTerm("You open the book"));
        checkTrue("precheck limit", !TermRenameRules.mightContainTerm("limit"));
        checkTrue("precheck choice alone", !TermRenameRules.mightContainTerm("Make a choice"));
        checkTrue("precheck army alone", !TermRenameRules.mightContainTerm("army"));

        // Every rule still passes the pre-check, including phrases and styled splits are not required here.
        String[] ruleSamples = {
                "god", "gods", "idol", "idols", "altar", "altars",
                "Necromancy", "Necromancer", "Necromancers", "Necro ", "Sorcery", "Sorcerer", "Sorcerers",
                "Witchery", "Witch", "Witches", "Shamanic", "Hexmark", "Grimoire", "Grimoires",
                "Phylactery", "Phylacteries", "Totem", "Totems", "Totemic", "Effigy", "Effigies",
                "Shrine", "Shrines", "Temple", "Temples", "Divine", "Devil", "Devils", "Devilguise",
                "Demon", "Demons", "Demonic", "Smite", "Archon", "Archons", "Devotion",
                "Şer", "Kader", "Kısmet", "Kismet", "Nazarlık", "Nazarlik",
                "Army of the Dead", "Book of Shadows", "Covenant of Blood", "Crystal Ball", "Crystal Balls",
                "Nazar Boncuğu", "Nazar Boncugu", "Kem Göz", "Kem Goz",
                "It will protect you from the evil eye", "The Omniscient",
                "Neither good nor bad, they are;", "Creation bends to our will.",
                "Cherish this mote of my might.", "Harness my wrath to awaken the dormant.",
                "choice and predestination", "You become closer to the gods!"
        };
        for (String sample : ruleSamples) {
            checkTrue("precheck covers " + sample, TermRenameRules.mightContainTerm(sample));
        }

        // Exceptions and plurals
        check("Devil Horns", "Fiend Horns");
        check("DEVIL HORNS", "FIEND HORNS");
        check("Devil Tail", "Horned Tail");
        check("Devil", "Horned");
        check("Demon", "Horned");
        check("Devils", "Fiends");
        check("Demons", "Fiends");
        check("Witch Hazel Train Track", "Witch Hazel Train Track");
        check("Witch Hazel Hanging Sign", "Witch Hazel Hanging Sign");
        check("Witch", "Arcanist");
        check("to divine in a modest radius around its user for ores", "to divine in a modest radius around its user for ores");
        check("Divine Altar", "Starbright Nexus");
        check("Divine", "Starbright");

        // Kader only in English
        check("Kader", "Sapphire Shard");
        checks++;
        String dutch = TermRenameRules.rewrite("Alleen items binnen kader verzamelen", false);
        if (!"Alleen items binnen kader verzamelen".equals(dutch)) {
            failed++;
            System.out.println("FAIL: non-English kader -> [" + dutch + "]");
        }
        checks++;
        String englishKader = TermRenameRules.rewrite("Kader", true);
        if (!"Sapphire Shard".equals(englishKader)) {
            failed++;
            System.out.println("FAIL: English Kader -> [" + englishKader + "]");
        }

        // Phrase-only rewrite leaves single words for draw time
        checks++;
        String phraseOnly = TermRenameRules.rewritePhrases("Book of Shadows and Witch");
        if (!"Book of Eventide and Witch".equals(phraseOnly)) {
            failed++;
            System.out.println("FAIL: phrase-only -> [" + phraseOnly + "]");
        }
        checks++;
        String afterDraw = TermRenameRules.rewrite(phraseOnly);
        if (!"Book of Eventide and Arcanist".equals(afterDraw)) {
            failed++;
            System.out.println("FAIL: draw after phrase -> [" + afterDraw + "]");
        }
        checks++;
        String twice = TermRenameRules.rewritePhrases(TermRenameRules.rewritePhrases("Army of the Dead"));
        if (!"Bone Brigade".equals(twice)) {
            failed++;
            System.out.println("FAIL: phrase rewrite not stable -> [" + twice + "]");
        }
        check("Witch Hazel", "Witch Hazel");
        checks++;
        String hazelPhraseOnly = TermRenameRules.rewritePhrases("Witch Hazel");
        if (!"Witch Hazel".equals(hazelPhraseOnly)) {
            failed++;
            System.out.println("FAIL: phrase-only witch hazel -> [" + hazelPhraseOnly + "]");
        }

        checkTrue("witch hazel emits no edit", TermRenameRules.computeEdits("Witch Hazel Train Track").isEmpty());
        checkTrue("to divine emits no edit", TermRenameRules.computeEdits("to divine in a modest radius").isEmpty());
        checkTrue("witch alone still edits", !TermRenameRules.computeEdits("Witch").isEmpty());


        // God-challenge altar -> Angel Beacon
        check("God Altar", "Angel Beacon");
        check("God Altars", "Angel Beacons");
        check("god altar", "angel beacon");
        check("god altars", "angel beacons");
        check("GOD ALTAR", "ANGEL BEACON");
        check("GOD ALTARS", "ANGEL BEACONS");
        check("God altars", "Angel beacons");
        check("Vault God Altars", "Vault Angel Beacons");
        check("Non Completed God Altar", "Non Completed Angel Beacon");
        check("God Altar's reward", "Angel Beacon's reward");
        check("God Altars' rewards", "Angel Beacons' rewards");
        check("Complete a God Altar", "Complete an Angel Beacon");
        check("A God Altar", "An Angel Beacon");
        check("A GOD ALTAR", "AN ANGEL BEACON");
        check("an god altar", "an angel beacon");
        check("an God Altar", "an Angel Beacon");
        check("a god altar", "an angel beacon");
        check("God  Altars", "Angel Beacons");
        check("God\nAltar", "Angel Beacon");
        check("Idona Altar", "Idona Beacon");
        check("Idona Altars", "Idona Beacons");
        check("idona altar", "idona beacon");
        check("idona altars", "idona beacons");
        check("IDONA ALTAR", "IDONA BEACON");
        check("IDONA ALTARS", "IDONA BEACONS");
        check("Idona's altar", "Idona's beacon");
        check("idona's altar", "idona's beacon");
        check("Idona's Altar", "Idona's Beacon");
        check("IDONA'S ALTAR", "IDONA'S BEACON");
        check("Idona Altar's reward", "Idona Beacon's reward");
        check("Idona God Altar", "Idona Beacon");
        check("Tenos Altar", "Tenos Beacon");
        check("Tenos Altars", "Tenos Beacons");
        check("tenos altar", "tenos beacon");
        check("tenos altars", "tenos beacons");
        check("TENOS ALTAR", "TENOS BEACON");
        check("TENOS ALTARS", "TENOS BEACONS");
        check("Tenos's altar", "Tenos's beacon");
        check("tenos's altar", "tenos's beacon");
        check("Tenos's Altar", "Tenos's Beacon");
        check("TENOS'S ALTAR", "TENOS'S BEACON");
        check("Tenos Altar's reward", "Tenos Beacon's reward");
        check("Tenos God Altar", "Tenos Beacon");
        check("Velara Altar", "Velara Beacon");
        check("Velara Altars", "Velara Beacons");
        check("velara altar", "velara beacon");
        check("velara altars", "velara beacons");
        check("VELARA ALTAR", "VELARA BEACON");
        check("VELARA ALTARS", "VELARA BEACONS");
        check("Velara's altar", "Velara's beacon");
        check("velara's altar", "velara's beacon");
        check("Velara's Altar", "Velara's Beacon");
        check("VELARA'S ALTAR", "VELARA'S BEACON");
        check("Velara Altar's reward", "Velara Beacon's reward");
        check("Velara God Altar", "Velara Beacon");
        check("Wendarr Altar", "Wendarr Beacon");
        check("Wendarr Altars", "Wendarr Beacons");
        check("wendarr altar", "wendarr beacon");
        check("wendarr altars", "wendarr beacons");
        check("WENDARR ALTAR", "WENDARR BEACON");
        check("WENDARR ALTARS", "WENDARR BEACONS");
        check("Wendarr's altar", "Wendarr's beacon");
        check("wendarr's altar", "wendarr's beacon");
        check("Wendarr's Altar", "Wendarr's Beacon");
        check("WENDARR'S ALTAR", "WENDARR'S BEACON");
        check("Wendarr Altar's reward", "Wendarr Beacon's reward");
        check("Wendarr God Altar", "Wendarr Beacon");
        // Article correction for the named variants
        check("a Idona Altar", "an Idona Beacon");
        check("an Tenos Altar", "a Tenos Beacon");
        check("a Velara Altar", "a Velara Beacon");
        check("a Idona's altar", "an Idona's beacon");
        check("an Wendarr's altar", "a Wendarr's beacon");
        // Pre-check and phrase-only rewriting before wrapping
        String[] godAltarInputs = {
            "God Altar",
            "God Altars",
            "god altar",
            "god altars",
            "GOD ALTAR",
            "GOD ALTARS",
            "God altars",
            "Vault God Altars",
            "Non Completed God Altar",
            "God Altar's reward",
            "God Altars' rewards",
            "Complete a God Altar",
            "A God Altar",
            "A GOD ALTAR",
            "an god altar",
            "an God Altar",
            "a god altar",
            "God  Altars",
            "God\nAltar",
            "Idona Altar",
            "Idona Altars",
            "idona altar",
            "idona altars",
            "IDONA ALTAR",
            "IDONA ALTARS",
            "Idona's altar",
            "idona's altar",
            "Idona's Altar",
            "IDONA'S ALTAR",
            "Idona Altar's reward",
            "Idona God Altar",
            "Tenos Altar",
            "Tenos Altars",
            "tenos altar",
            "tenos altars",
            "TENOS ALTAR",
            "TENOS ALTARS",
            "Tenos's altar",
            "tenos's altar",
            "Tenos's Altar",
            "TENOS'S ALTAR",
            "Tenos Altar's reward",
            "Tenos God Altar",
            "Velara Altar",
            "Velara Altars",
            "velara altar",
            "velara altars",
            "VELARA ALTAR",
            "VELARA ALTARS",
            "Velara's altar",
            "velara's altar",
            "Velara's Altar",
            "VELARA'S ALTAR",
            "Velara Altar's reward",
            "Velara God Altar",
            "Wendarr Altar",
            "Wendarr Altars",
            "wendarr altar",
            "wendarr altars",
            "WENDARR ALTAR",
            "WENDARR ALTARS",
            "Wendarr's altar",
            "wendarr's altar",
            "Wendarr's Altar",
            "WENDARR'S ALTAR",
            "Wendarr Altar's reward",
            "Wendarr God Altar",
        };
        for (String input : godAltarInputs) {
            checkTrue("pre-check " + input, TermRenameRules.mightContainTerm(input));
            checkTrue("phrase-only " + input,
                    TermRenameRules.rewritePhrases(input).equals(TermRenameRules.rewrite(input)));
            String rewritten = TermRenameRules.rewrite(input);
            check(TermRenameRules.rewrite(rewritten), rewritten);
        }
        checkTrue("phrase-only God Altar leaves Skill Altar for draw time",
                "Angel Beacon and Skill Altar".equals(TermRenameRules.rewritePhrases("God Altar and Skill Altar")));
        // JEI indexes lowercase display names and renamed aliases
        String jeiGodAltar = TermRenameRules.rewrite("god altar");
        check(jeiGodAltar, "angel beacon");
        checkTrue("JEI partial beacon", jeiGodAltar.toLowerCase(java.util.Locale.ROOT).contains("beacon"));
        checkTrue("JEI partial beac", jeiGodAltar.toLowerCase(java.util.Locale.ROOT).contains("beac"));
        checkTrue("JEI idona beacon", TermRenameRules.rewrite("idona altar").contains("beacon"));
        checkTrue("JEI tenos beacon", TermRenameRules.rewrite("tenos altar").contains("beacon"));
        checkTrue("JEI velara beacon", TermRenameRules.rewrite("velara altar").contains("beacon"));
        checkTrue("JEI wendarr beacon", TermRenameRules.rewrite("wendarr altar").contains("beacon"));
        // Other altars and vanilla Beacon keep their previous behavior
        check("Skill Altar", "Skill Nexus");
        check("Skill Altars", "Skill Nexuses");
        check("Vault Altar", "Vault Nexus");
        check("Vault Altars", "Vault Nexuses");
        check("Vault Greed Altar", "Vault Greed Nexus");
        check("Divine Altar", "Starbright Nexus");
        check("Divine Altars", "Starbright Nexuses");
        check("Imbuement Altar", "Imbuement Nexus");
        check("Enhancement Altars", "Enhancement Nexuses");
        check("Scavenger Altar", "Scavenger Nexus");
        check("Reclamation Altar", "Reclamation Nexus");
        check("Rune Altar", "Rune Nexus");
        check("Altar Chest", "Nexus Chest");
        check("When completing an altar", "When completing a nexus");
        check("Runic Altar", "Runic Altar");
        check("Runic Altars and God Altars", "Runic Altars and Angel Beacons");
        check("Place it upon the altar. God Altar", "Place it upon the altar. Angel Beacon");
        check("Realm of the Gods", "Realm of the Gods");
        check("God, Altar", "Angel, Nexus");
        check("God Altarstone", "Angel Altarstone");
        check("Demigod Altar", "Demigod Nexus");
        check("Idona's Idol", "Idona's Token");
        check("the_vault:god_altar", "the_vault:god_altar");
        check("block.the_vault.god_altar", "block.the_vault.god_altar");
        check("Beacon", "Beacon");
        check("a Beacon", "a Beacon");
        check("Beacon and God Altar", "Beacon and Angel Beacon");
        // Angel Beacon: plurals, possessives, curly apostrophes, and longer named phrases
        String[] angelNames = {"Idona", "Tenos", "Velara", "Wendarr"};
        for (String name : angelNames) {
            String lowerName = name.toLowerCase(java.util.Locale.ROOT);
            for (String ap : new String[] {"'", "\u2019"}) {
                checkPhrase(name + ap + "s Altar", name + ap + "s Beacon");
                checkPhrase(lowerName + ap + "s altar", lowerName + ap + "s beacon");
                for (String owner : new String[] {name + ap + "s", name + ap}) {
                    checkPhrase(owner + " Altar", owner + " Beacon");
                    checkPhrase(owner + " altar", owner + " beacon");
                    checkPhrase(owner + " altars", owner + " beacons");
                    checkPhrase(owner + " Altars", owner + " Beacons");
                    checkPhrase(owner + " Altars" + ap, owner + " Beacons" + ap);
                    checkPhrase(owner + " Altar" + ap + "s reward", owner + " Beacon" + ap + "s reward");
                    String lo = owner.toLowerCase(java.util.Locale.ROOT);
                    String up = owner.toUpperCase(java.util.Locale.ROOT);
                    checkPhrase(lo + " altars", lo + " beacons");
                    checkPhrase(up + " ALTAR", up + " BEACON");
                    checkPhrase(up + " ALTARS", up + " BEACONS");
                    checkPhrase(owner + " God Altar", owner + " Beacon");
                    checkPhrase(owner + " God Altars", owner + " Beacons");
                }
            }
            checkPhrase(name + " God Altar", name + " Beacon");
            checkPhrase(name + " God Altars", name + " Beacons");
            checkPhrase(lowerName + " god altar", lowerName + " beacon");
            checkPhrase(lowerName + " god altars", lowerName + " beacons");
            checkPhrase(name.toUpperCase(java.util.Locale.ROOT) + " GOD ALTARS",
                    name.toUpperCase(java.util.Locale.ROOT) + " BEACONS");
            // Negative and boundary cases
            check("X" + name + " God Altars", "X" + name + " Angel Beacons");
            check(name + " God Altarstone", name + " Angel Altarstone");
            check(name + "\u2019s Altarstone", name + "\u2019s Altarstone");
            check(name + "\u2019s Keystone", name + "\u2019s Keystone");
            check(name + "\u2019sx altars", name + "\u2019sx nexuses");
            check(name + ", God Altars", name + ", Angel Beacons");
            check("\u2018" + name + " Altar\u2019", "\u2018" + name + " Beacon\u2019");
        }
        for (String ap : new String[] {"'", "\u2019"}) {
            String[][] godForms = {
                {"God's Altar", "Angel's Beacon"},
                {"god's altar", "angel's beacon"},
                {"GOD'S ALTAR", "ANGEL'S BEACON"},
                {"God's Altars", "Angel's Beacons"},
                {"god's altars", "angel's beacons"},
                {"GOD'S ALTARS", "ANGEL'S BEACONS"},
                {"God's altar", "Angel's beacon"},
                {"God's Altar's reward", "Angel's Beacon's reward"},
                {"God's Altars' rewards", "Angel's Beacons' rewards"},
                {"Gods' Altar", "Angels' Beacon"},
                {"gods' altar", "angels' beacon"},
                {"Gods' Altars", "Angels' Beacons"},
                {"gods' altars", "angels' beacons"},
                {"GODS' ALTARS", "ANGELS' BEACONS"},
                {"God Altars", "Angel Beacons"},
                {"a God's Altar", "an Angel's Beacon"},
                {"Complete a god's altars", "Complete an angel's beacons"},
                // General possessives keep the apostrophe and remain word boundaries
                {"God's Blessing", "Angel's Blessing"},
                {"Gods' Favors", "Angels' Favors"},
                {"Altar's Flame", "Nexus's Flame"},
                {"Idol's Power", "Token's Power"},
                {"Sorcerer's", "Mana Mage's"},
                {"Witches'", "Arcanists'"},
                {"Army of the Dead's", "Bone Brigade's"},
                {"Crystal Ball's", "Mana Orb's"},
                {"'God' and 'Altar'", "'Angel' and 'Nexus'"},
                {"Godaxe's power", "Godaxe's power"},
                {"Demigod's Altar", "Demigod's Nexus"},
                {"We don't need gods here.", "We don't need gods here."},
                {"WE DON'T NEED GODS here.", "WE DON'T NEED GODS here."},
                {"Trickster God's", "Trickster God's"}
            };
            for (String[] pair : godForms) {
                String input = pair[0].replace("'", ap);
                String expected = pair[1].replace("'", ap);
                check(input, expected);
                checkTrue("pre-check or unchanged possessive " + input,
                        TermRenameRules.mightContainTerm(input));
            }
        }
        checkPhrase("Gods Altars", "Angels Beacons");
        checkPhrase("Gods Altar", "Angels Beacon");
        checkPhrase("gods altars", "angels beacons");
        checkPhrase("GODS ALTAR", "ANGELS BEACON");
        check("Goddess's Altars", "Goddess's Nexuses");
        check("God's Divine Altar", "Angel's Starbright Nexus");
        check("God's Runic Altar", "Angel's Runic Altar");
        check("\u00A7aIdona\u2019s\u00A7r Altars", "\u00A7a\u00A7rIdona\u2019s Beacons");

        // Patchouli commands, resource locations, and paths are never rewritten
        check("$(l:the_vault/altars)Vault God Altars$()", "$(l:the_vault/altars)Vault Angel Beacons$()");
        check("$(l:the_vault/vault_god_altars)$(l)Vault God Altars$().",
              "$(l:the_vault/vault_god_altars)$(l)Vault Angel Beacons$().");
        check("$(l)Altar$()", "$(l)Nexus$()");
        check("Altar$(), God$()", "Nexus$(), Angel$()");
        check("$(br2)God Altars$(br)Temple", "$(br2)Angel Beacons$(br)Gallery");
        check("$(t:God Altars)Idona's Altars$(/t)", "$(t:God Altars)Idona's Beacons$(/t)");
        check("$(unknown altar God)God Altars", "$(unknown altar God)Angel Beacons");
        check("$(k:altar) and $(l:https://example.com/altar#god)Temple$(/l)",
              "$(k:altar) and $(l:https://example.com/altar#god)Gallery$(/l)");
        check("a $(l:god)God Altar", "a $(l:god)Angel Beacon");
        check("$(a) God", "$(a) Angel");
        check("$(a )God", "$(a )Angel");
        check("$(a  ) Temple", "$(a  ) Gallery");
        check("$an God", "$an Angel");
        check("Price $5 for a God Altar", "Price $5 for an Angel Beacon");
        check("Altar $(l:the_vault/altars", "Nexus $(l:the_vault/altars");
        check("$(l:God Altars", "$(l:God Altars");
        check("\u00A7a$\u00A7r(l:altar) God Altar$()", "\u00A7a$\u00A7r(l:altar) Angel Beacon$()");

        String[] protectedTokens = {
            "the_vault:god_altar",
            "the_vault:altar",
            "THE_VAULT:GOD",
            "minecraft:witch",
            "the_vault:gear/focus/grimoire",
            "the_vault:card/icon/necromancy#altar",
            "#the_vault:altars",
            "the_vault:gate_lock",
            "temple:stone",
            "altar-stone/god",
            "god-altar:stone",
            "config/the_vault/gen/1.0/palettes/gate_lock/gods.json",
            "the_vault/altars",
            "/altar",
            "/-altar",
            "altar/",
            "config\\the_vault\\temple.json",
            "https://example.com/altar?item=god&other=temple",
            "l:altar",
            ":altars"
        };
        for (String token : protectedTokens) {
            check(token, token);
            check("God Altar (" + token + "), Temple.", "Angel Beacon (" + token + "), Gallery.");
            check("$(l)" + token + "$() Altar", "$(l)" + token + "$() Nexus");
            checkTrue("phrase-only protected " + token, TermRenameRules.rewritePhrases(token).equals(token));
            checkTrue("formatted edits protected " + token, TermRenameRules.computeEdits(token).isEmpty());
        }
        check("God Altar/path", "Angel Altar/path");
        check("God Altar:path", "Angel Altar:path");
        check("Idona's Altars-old/path", "Idona's Altars-old/path");
        check("Idona God Altars:vault", "Idona Angel Altars:vault");
        check("$(God Altars Idol Temple) Idona God Altars", "$(God Altars Idol Temple) Idona Beacons");
        checkTrue("phrase-only command", "$(God Altars) Angel Beacons"
                .equals(TermRenameRules.rewritePhrases("$(God Altars) God Altars")));
        checkTrue("formatted edits command", TermRenameRules.computeEdits("$(God Altars)").isEmpty());
        check("x/a God", "x/a Angel");
        check("x/a God Altar", "x/a Angel Beacon");
        check("x/an Temple", "x/an Gallery");
        check("x/an Idol", "x/an Token");

        // Ordinary punctuation and surrounding text still rename
        check("God Altar: open", "Angel Beacon: open");
        check("God Altar:", "Angel Beacon:");
        check("(Altar:) (Temple)", "(Nexus:) (Gallery)");
        check("Altar / Temple", "Nexus / Gallery");
        check("Altar. Temple?", "Nexus. Gallery?");
        check("Altar-Temple", "Nexus-Gallery");
        check("{id:altar}", "{id:altar}");
        check("\"the_vault:temple\", \"Temple\"", "\"the_vault:temple\", \"Gallery\"");
        check("<gray>a <#d80000>Idona God Altar<gray>.", "<gray>a <#d80000>Idona Beacon<gray>.");
        check("an Idona God Altar", "an Idona Beacon");
        check("a Idona God Altar", "an Idona Beacon");

        System.out.println((failed == 0 ? "ALL PASSED" : "FAILED") + ": " + (checks - failed) + "/" + checks + " checks passed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
