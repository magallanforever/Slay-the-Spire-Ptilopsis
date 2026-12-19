package Ptilopsis.threads;

import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.HashCollision;
import Ptilopsis.cards.HashSalt;
import Ptilopsis.cards.SSHProtocol;
import Ptilopsis.cards.UltimateExploit;
import Ptilopsis.cards.AsymmetricEncryption;
import Ptilopsis.powers.AsymmetricEncryptionPower;
import Ptilopsis.powers.MasterTheoremPower;
import Ptilopsis.actions.CipherChoiceAction;
import Ptilopsis.actions.ApplyMasterTheoremAction;
import Ptilopsis.powers.CipherGrowthPower;
import Ptilopsis.powers.CipherGrowthPower.Kind;
import Ptilopsis.threads.effects.CipherThreadEffect;
import Ptilopsis.ui.ThreadPreview;
import basemod.ReflectionHacks;
import com.evacipated.cardcrawl.modthespire.lib.SpireField;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardQueueItem;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.DexterityPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.screens.CardRewardScreen;
import com.megacrit.cardcrawl.random.Random;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class CipherThreadTest {
    static void run(AbstractPlayer player) throws Exception {
        List<AbstractMonster> enemies = new ArrayList<>(AbstractDungeon.getMonsters().monsters);
        SpireField<Set<ThreadCardPlayback>> original = ThreadCardPlayback.Origin.ancestors;
        ThreadCardPlayback.Origin.ancestors = ThreadCombatTest.playbackOriginField();
        try {
            player.powers.clear();
            player.orbs.clear();
            player.cardInUse = null;
            AbstractDungeon.actionManager = new GameActionManager();
            AbstractMonster enemy = ThreadCombatTest.bare(JawWorm.class);
            enemy.powers = new ArrayList<>();
            enemy.currentHealth = enemy.maxHealth = 100;
            AbstractDungeon.getMonsters().monsters.clear();
            AbstractDungeon.getMonsters().monsters.add(enemy);

            CipherThreadEffect encryption = new CipherThreadEffect(Kind.ENCRYPTION, true);
            CipherThreadEffect decryption = new CipherThreadEffect(Kind.DECRYPTION, false);
            ThreadPreview hover = new ThreadPreview(encryption, false);
            check(hover.makeTips(0).get(0).body.contains("#y4")
                    && hover.makeTips(0).get(0).body.contains("increased by 3"), "preview shows upgraded initial value");
            check(player.powers.isEmpty() && AbstractDungeon.actionManager.cardQueue.isEmpty(), "preview cannot grow or play tokens");
            encryption.onConstruct(player);
            check(AbstractDungeon.actionManager.cardQueue.isEmpty(), "construct does not activate the effect");
            check(encryption.makeDestructPreviewCards().size() == 1
                    && !hover.makeTips(0).get(0).body.contains("Destruct: None"), "upgraded destruct preview shows 1 effect");

            encryption.atEndOfTurn(player);
            new CipherThreadEffect(Kind.ENCRYPTION, false).atEndOfTurn(player);
            decryption.atEndOfTurn(player);
            check(AbstractDungeon.actionManager.cardQueue.size() == 3, "all functions execute once");
            resolve(player, enemy, 4, true);
            resolve(player, enemy, 2, true);
            resolve(player, enemy, 1, false);
            check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 3
                    && CipherGrowthPower.baseValue(player, Kind.DECRYPTION) == 2, "shared but independent growth");
            AbstractPower encPower = player.getPower(Kind.ENCRYPTION.powerId());
            AbstractPower decPower = player.getPower(Kind.DECRYPTION.powerId());
            check(encPower != null && encPower.amount == 3 && encPower.description.contains("3")
                    && decPower != null && decPower.amount == 2 && decPower.description.contains("2"),
                    "cipher buff stack count and tooltip display current value");
            check(hover.makeTips(0).get(0).body.contains("#y6"), "an already-open hover refreshes growing values");

            encryption.onDestruct(player);
            check(AbstractDungeon.actionManager.cardQueue.size() == 1, "upgraded thread destruct activates once");
            resolve(player, enemy, 6, true);
            CipherThreadEffect replacement = new CipherThreadEffect(Kind.ENCRYPTION, false);
            replacement.atEndOfTurn(player);
            resolve(player, enemy, 4, true);
            check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 5, "replacement inherits destruct growth after removal");

            player.powers.add(new StrengthPower(player, 2));
            player.powers.add(new DexterityPower(player, 3));
            replacement.atEndOfTurn(player);
            resolve(player, enemy, 7, true);
            new CipherThreadEffect(Kind.DECRYPTION, true).atEndOfTurn(player);
            resolve(player, enemy, 8, false);
            check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 6
                    && CipherGrowthPower.baseValue(player, Kind.DECRYPTION) == 3,
                    "Strength/Dexterity affect output but do not become permanent growth");

            player.orbs.add(new ThreadOrb(false, replacement));
            player.orbs.add(new ThreadOrb(false, decryption));
            ThreadNetwork.forPlayer(player).triggerAllEndOfTurnEffects();
            resolve(player, enemy, 8, true);
            resolve(player, enemy, 6, false);
            ThreadNetwork.forPlayer(player).triggerAllDestructEffects();
            resolve(player, enemy, 9, true);
            resolve(player, enemy, 7, false);
            check(player.orbs.size() == 2 && !((ThreadOrb) player.orbs.get(0)).isEmpty(),
                    "destruct-only triggers activate and grow without removing threads");
            for (AbstractPower power : new ArrayList<>(player.powers)) {
                power.atEndOfTurn(true);
                power.atEndOfRound();
            }
            check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 8, "growth survives turns");

            player.powers.clear(); // Native pre-battle setup clears player powers.
            check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 1
                    && CipherGrowthPower.baseValue(player, Kind.DECRYPTION) == 1, "new combat starts both counters at 1");
            testFocus(player, enemy);
            testHashSalt(player, enemy);
            testSSH(player, enemy);
            testUltimateExploit(player, enemy);
            testAsymmetricEncryption(player, enemy);
            testHashCollision(player, enemy);
            new ThreadEffectCard(ThreadEffectCard.Effect.ENCRYPTION, 1).use(player, null);
            check(AbstractDungeon.actionManager.actions.isEmpty(), "unresolved attack without target cannot grow");
            enemy.isDead = true;
            enemy.isDying = true;
            replacement.atEndOfTurn(player);
            check(AbstractDungeon.actionManager.cardQueue.isEmpty(), "finished combat cannot enqueue or grow tokens");
        } finally {
            ThreadCardPlayback.Origin.ancestors = original;
            AbstractDungeon.getMonsters().monsters.clear();
            AbstractDungeon.getMonsters().monsters.addAll(enemies);
            player.powers.clear();
            player.orbs.clear();
            player.cardInUse = null;
            AbstractDungeon.actionManager = new GameActionManager();
        }
        System.out.println("cipher_threads_ok");
    }

    private static void testFocus(AbstractPlayer player, AbstractMonster enemy) {
        FocusPower focus = new FocusPower(player, 0);
        player.powers.add(focus);
        CipherThreadEffect encryption = new CipherThreadEffect(Kind.ENCRYPTION, true);
        CipherThreadEffect decryption = new CipherThreadEffect(Kind.DECRYPTION, false);
        ThreadPreview encryptionHover = new ThreadPreview(encryption, false);
        ThreadPreview decryptionHover = new ThreadPreview(decryption, false);
        int[][] cases = {{3, 7, 4}, {-1, 4, 1}, {-10, 0, 0}};
        for (int i = 0; i < cases.length; i++) {
            int[] expected = cases[i];
            encryption.atEndOfTurn(player);
            decryption.triggerDestructEffect(player);
            // The queued copies and open hovers must both use the new Focus value.
            focus.amount = expected[0];
            check(encryptionHover.makeTips(0).get(0).body.contains("#y" + expected[1] + " damage"),
                    "fixed Encryption hover updates with Focus " + focus.amount);
            check(decryptionHover.makeTips(0).get(0).body.contains("#y" + expected[2] + " Block"),
                    "fixed Decryption hover updates with Focus " + focus.amount);
            resolve(player, enemy, expected[1], true);
            resolve(player, enemy, expected[2], false);
            check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == i + 2
                    && CipherGrowthPower.baseValue(player, Kind.DECRYPTION) == i + 2,
                    "both fixed ciphers grow by exactly 1 with Focus " + focus.amount);
        }
        player.powers.clear();
    }

    private static void testHashCollision(AbstractPlayer player, AbstractMonster enemy) throws Exception {
        List<AbstractMonster> enemies = AbstractDungeon.getMonsters().monsters;
        AbstractMonster halfDead = ThreadCombatTest.bare(JawWorm.class);
        halfDead.powers = new ArrayList<>();
        halfDead.currentHealth = 10;
        halfDead.halfDead = true;
        AbstractMonster zeroHp = ThreadCombatTest.bare(JawWorm.class);
        zeroHp.powers = new ArrayList<>();
        Random savedRng = AbstractDungeon.cardRandomRng;
        AbstractDungeon.cardRandomRng = new Random(23L);
        enemies.add(0, halfDead);
        enemies.add(0, zeroHp);
        player.orbs.clear();
        AbstractDungeon.actionManager = new GameActionManager();
        List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
        try {
            for (boolean upgraded : new boolean[] {false, true}) {
                player.powers.clear();
                player.powers.add(new AsymmetricEncryptionPower(player));
                player.powers.add(new FocusPower(player, upgraded ? -9 : 3));
                HashCollision card = new HashCollision();
                if (upgraded) { card.upgrade(); }
                card.calculateCardDamage(enemy);
                card.use(player, enemy);
                checkCollisionDamage(actions.remove(0), enemy, upgraded ? 4 : 3);
                check(actions.size() == 1, "queue the first Encryption after the attack");
                int activations = upgraded ? 2 : 1;
                for (int i = 1; i <= activations; i++) {
                    AbstractGameAction activate = actions.remove(0);
                    activate.update();
                    activate.update();
                    check(activate.isDone && actions.size() == (i < activations ? 3 : 2),
                            "each activation queues its own hit and growth before any continuation");
                    checkCollisionDamage(actions.remove(0), enemy, i);
                    check(actions.get(0) instanceof ApplyPowerAction, "Encryption applies growth after dealing damage");
                    applyGrowth(player, (ApplyPowerAction) actions.remove(0));
                    check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == i + 1,
                            "the next activation sees accumulated growth without the thread upgrade bonus");
                }
                check(actions.isEmpty() && AbstractDungeon.actionManager.cardQueue.isEmpty(),
                        "direct Encryption uses no additional card plays");
            }

            new HashCollision().use(player, enemy);
            actions.remove(0);
            enemy.isDying = true;
            actions.remove(0).update();
            check(actions.isEmpty(), "without a living target, Encryption produces no damage or growth");
        } finally {
            enemy.isDying = false;
            enemies.remove(halfDead);
            enemies.remove(zeroHp);
            player.powers.clear();
            AbstractDungeon.cardRandomRng = savedRng;
        }
    }

    private static void checkCollisionDamage(AbstractGameAction action, AbstractMonster enemy, int expected) {
        check(action instanceof DamageAction && action.target == enemy, "Hash Collision damage targets a living enemy");
        DamageInfo info = ReflectionHacks.getPrivate(action, DamageAction.class, "info");
        check(info.output == expected, "expected Hash Collision damage " + expected + ", got " + info.output);
    }

    private static void testAsymmetricEncryption(AbstractPlayer player, AbstractMonster enemy) {
        player.powers.clear();
        player.orbs.clear();
        AbstractDungeon.actionManager = new GameActionManager();
        player.powers.add(new CipherGrowthPower(player, Kind.ENCRYPTION, 3));
        player.powers.add(new CipherGrowthPower(player, Kind.DECRYPTION, 4));
        CipherThreadEffect encryption = new CipherThreadEffect(Kind.ENCRYPTION, false);
        CipherThreadEffect decryption = new CipherThreadEffect(Kind.DECRYPTION, true);
        player.orbs.add(new ThreadOrb(false, encryption));
        player.orbs.add(new ThreadOrb(false, decryption));
        ThreadPreview hover = new ThreadPreview(encryption, false);
        check(hover.makeTips(0).get(0).body.contains("#y3"), "pre-upgrade hover includes existing growth");
        encryption.atEndOfTurn(player); // Upgrade must also reach an already queued effect.
        AsymmetricEncryption card = new AsymmetricEncryption();
        check(card.cost == 2 && card.type == AbstractCard.CardType.POWER
                && card.rarity == AbstractCard.CardRarity.UNCOMMON, "Asymmetric Encryption card properties");
        card.use(player, null);
        ApplyPowerAction apply = (ApplyPowerAction) AbstractDungeon.actionManager.actions.remove(0);
        AsymmetricEncryptionPower power = ReflectionHacks.getPrivate(apply, ApplyPowerAction.class, "powerToApply");
        check(apply.target == player, "upgrade policy belongs to the player");
        // Apply the native initial/stack callbacks without graphical effects.
        player.powers.add(power);
        power.onInitialApplication();
        check(player.orbs.get(0).name.endsWith("+") && player.orbs.get(1).name.endsWith("+"),
                "all current cipher thread names update");
        check(hover.makeTips(0).get(0).body.contains("#y6")
                && hover.makeTips(0).get(0).body.contains("increased by 3"), "cached hover upgrades immediately");
        check(CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 3
                && CipherGrowthPower.baseValue(player, Kind.DECRYPTION) == 4, "upgrading preserves growth counters");
        resolve(player, enemy, 6, true);
        ThreadEffectCard direct = new ThreadEffectCard(ThreadEffectCard.Effect.ENCRYPTION, 1);
        direct.applyPowers();
        check(direct.damage == 4 && !direct.upgraded, "direct activation shares growth but is not a thread upgrade");
        encryption.atEndOfTurn(player);
        decryption.atEndOfTurn(player);
        check(AbstractDungeon.actionManager.cardQueue.size() == 2, "each upgraded function executes once");
        resolve(player, enemy, 7, true);
        resolve(player, enemy, 7, false); // Intrinsically upgraded thread does not get +3 twice.
        CipherThreadEffect futureEncryption = new CipherThreadEffect(Kind.ENCRYPTION, false);
        CipherThreadEffect futureDecryption = new CipherThreadEffect(Kind.DECRYPTION, false);
        check(futureEncryption.getDisplayName().endsWith("+") && futureDecryption.getDisplayName().endsWith("+"),
                "future threads inherit the upgrade policy");
        futureEncryption.atEndOfTurn(player);
        futureDecryption.atEndOfTurn(player);
        resolve(player, enemy, 8, true);
        resolve(player, enemy, 8, false);
        futureEncryption.onDestruct(player);
        futureDecryption.onDestruct(player);
        check(AbstractDungeon.actionManager.cardQueue.size() == 2, "each upgraded destruct executes once");
        resolve(player, enemy, 9, true);
        resolve(player, enemy, 9, false);
        card.upgrade();
        card.upgrade();
        check(card.cost == 1 && card.timesUpgraded == 1, "card upgrade only reduces cost once");
        card.use(player, null);
        ApplyPowerAction repeated = (ApplyPowerAction) AbstractDungeon.actionManager.actions.remove(0);
        power.stackPower(repeated.amount);
        ThreadEffectCard afterRepeat = (ThreadEffectCard) futureEncryption.makePreviewCards().get(0);
        afterRepeat.applyPowers();
        check(power.amount == -1 && afterRepeat.damage == 10
                && CipherGrowthPower.baseValue(player, Kind.ENCRYPTION) == 7,
                "repeated powers neither add upgrade bonuses nor alter growth");
        AbstractCard copy = afterRepeat.makeStatEquivalentCopy();
        copy.applyPowers();
        check(copy.upgraded && copy.damage == 10, "thread token copies retain exactly one upgrade");
        player.orbs.clear();
        player.powers.clear(); // Native battle reset removes the policy and growth.
        ThreadEffectCard nextBattle = (ThreadEffectCard) new CipherThreadEffect(Kind.DECRYPTION, false)
                .makePreviewCards().get(0);
        nextBattle.applyPowers();
        check(!nextBattle.upgraded && nextBattle.block == 1, "next battle starts with ordinary threads");
    }

    private static void testUltimateExploit(AbstractPlayer player, AbstractMonster enemy) {
        int slots = player.maxOrbs;
        try {
            for (int scenario = 0; scenario < 2; scenario++) {
                boolean upgraded = scenario == 1;
                player.powers.clear();
                player.powers.add(new StrengthPower(player, 2));
                player.powers.add(new DexterityPower(player, 3));
                player.orbs.clear();
                player.maxOrbs = 2;
                player.orbs.add(new EmptyOrbSlot());
                player.orbs.add(new EmptyOrbSlot());
                AbstractDungeon.actionManager = new GameActionManager();
                if (upgraded) {
                    ThreadNetwork.forPlayer(player).installReadOnly(new CipherThreadEffect(Kind.ENCRYPTION, false));
                    ThreadNetwork.forPlayer(player).installReadOnly(new CipherThreadEffect(Kind.DECRYPTION, false));
                }
                UltimateExploit card = new UltimateExploit();
                if (upgraded) { card.upgrade(); card.upgrade(); }
                int base = upgraded ? 5 : 3;
                check(card.cost == 2 && card.rarity == AbstractCard.CardRarity.UNCOMMON
                        && card.type == AbstractCard.CardType.ATTACK && !card.exhaust
                        && card.timesUpgraded == (upgraded ? 1 : 0), "Ultimate Exploit card properties");
                card.calculateCardDamage(enemy);
                card.use(player, enemy);
                List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
                check(actions.size() == 5 && actions.get(0) instanceof DamageAction
                        && actions.get(1) instanceof ApplyMasterTheoremAction && actions.get(2) instanceof GainBlockAction,
                        "damage, theorem, block, then both threads");
                DamageAction damage = (DamageAction) actions.remove(0);
                DamageInfo info = ReflectionHacks.getPrivate(damage, DamageAction.class, "info");
                actions.remove(0).update();
                ApplyPowerAction apply = (ApplyPowerAction) actions.remove(0);
                AbstractPower theorem = ReflectionHacks.getPrivate(apply, ApplyPowerAction.class, "powerToApply");
                check(info.output == base + 2 && damage.target == enemy
                        && theorem instanceof MasterTheoremPower && theorem.amount == base && apply.target == enemy
                        && actions.remove(0).amount == base + 3, "damage/block modifiers do not change theorem");
                int budget = 300;
                while (!actions.isEmpty()) {
                    AbstractGameAction action = actions.remove(0);
                    while (!action.isDone && budget-- > 0) { action.update(); }
                    check(action.isDone, "both construction actions and native overflow finish");
                }
                check(ThreadNetwork.threadCount(player) == 2, "constructs exactly 2 threads");
                for (int i = 0; i < 2; i++) {
                    ThreadOrb thread = (ThreadOrb) player.orbs.get(i);
                    check(!thread.isMutable() && thread.name.equals(new CipherThreadEffect(
                            i == 0 ? Kind.ENCRYPTION : Kind.DECRYPTION, false).getDisplayName()),
                            "normal fixed Encryption precedes Decryption even in full slots");
                }
                if (upgraded) {
                    check(AbstractDungeon.actionManager.cardQueue.size() == 2, "full slots evoke each old thread once");
                    resolve(player, enemy, 3, true);
                    resolve(player, enemy, 4, false);
                } else {
                    check(AbstractDungeon.actionManager.cardQueue.isEmpty(), "construction has no spontaneous activation");
                }
                ThreadNetwork.forPlayer(player).triggerAllEndOfTurnEffects();
                check(AbstractDungeon.actionManager.cardQueue.size() == 2, "upgrading the card does not upgrade threads");
                resolve(player, enemy, upgraded ? 4 : 3, true);
                resolve(player, enemy, upgraded ? 5 : 4, false);
            }
        } finally {
            player.maxOrbs = slots;
            player.orbs.clear();
            player.powers.clear();
            AbstractDungeon.actionManager = new GameActionManager();
        }
    }

    private static void testSSH(AbstractPlayer player, AbstractMonster enemy) throws Exception {
        CardRewardScreen savedScreen = AbstractDungeon.cardRewardScreen;
        boolean savedScreenUp = AbstractDungeon.isScreenUp;
        int slots = player.maxOrbs;
        try {
            MockChoiceScreen screen = ThreadCombatTest.bare(MockChoiceScreen.class);
            AbstractDungeon.cardRewardScreen = screen;
            player.powers.clear();
            player.powers.add(new AsymmetricEncryptionPower(player));
            for (CipherChoiceAction.Mode mode : CipherChoiceAction.Mode.values()) {
                AbstractDungeon.isScreenUp = false;
                CipherChoiceAction choice = new CipherChoiceAction(player, 1, mode);
                choice.update();
                int expected = mode == CipherChoiceAction.Mode.CONSTRUCT ? 4 : 1;
                check(screen.rewardGroup.get(0).damage == expected && screen.rewardGroup.get(1).block == expected,
                        "only construction previews include the thread upgrade");
            }
            for (int scenario = 0; scenario < 4; scenario++) {
                boolean upgraded = scenario == 1;
                player.powers.clear();
                player.orbs.clear();
                player.maxOrbs = scenario == 2 ? 2 : scenario == 3 ? 0 : 3;
                for (int i = 0; i < player.maxOrbs; i++) { player.orbs.add(new EmptyOrbSlot()); }
                if (scenario == 2) {
                    ThreadNetwork.forPlayer(player).installReadOnly(new CipherThreadEffect(Kind.ENCRYPTION, true));
                    ThreadNetwork.forPlayer(player).installReadOnly(new CipherThreadEffect(Kind.DECRYPTION, false));
                }
                AbstractDungeon.actionManager = new GameActionManager();
                AbstractDungeon.isScreenUp = false;
                screen.openCount = 0;
                SSHProtocol card = new SSHProtocol();
                if (upgraded) { card.upgrade(); card.upgrade(); }
                int count = upgraded ? 4 : 3;
                check(card.cost == 2 && card.magicNumber == count && card.exhaust == !upgraded
                        && card.type == AbstractCard.CardType.SKILL && card.rarity == AbstractCard.CardRarity.COMMON
                        && card.timesUpgraded == (upgraded ? 1 : 0), "SSH cost, rarity, count and upgrade");
                card.use(player, null);
                List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
                for (int i = 0; i < count; i++) {
                    check(actions.size() == 1 && actions.get(0) instanceof CipherChoiceAction, "one SSH choice at a time");
                    AbstractGameAction choose = actions.remove(0);
                    choose.update();
                    check(screen.prompt.contains("construct") && screen.prompt.endsWith("(" + (i + 1) + "/" + count + ")"),
                            "construction prompt and progress");
                    int pick = scenario == 2 ? (i == 1 ? 0 : 1) : i % 2;
                    screen.discoveryCard = screen.rewardGroup.get(pick);
                    AbstractDungeon.isScreenUp = false;
                    choose.update();
                    choose.update();
                    check(choose.isDone, "construction resolves once");
                    // A full native orb row queues animation, evoke and channel before the next choice.
                    int budget = 300;
                    while (!actions.isEmpty() && !(actions.get(0) instanceof CipherChoiceAction)) {
                        AbstractGameAction nativeAction = actions.remove(0);
                        while (!nativeAction.isDone && budget-- > 0) { nativeAction.update(); }
                        check(nativeAction.isDone, "native overflow channel actions finish");
                    }
                }
                check(screen.openCount == count && actions.isEmpty(), "SSH chooses exactly its displayed count: scenario "
                        + scenario + ", opens " + screen.openCount + ", actions " + actions);
                check(ThreadNetwork.threadCount(player) == player.maxOrbs, "fills available slots, respecting zero slots");
                for (com.megacrit.cardcrawl.orbs.AbstractOrb orb : player.orbs) {
                    ThreadOrb thread = (ThreadOrb) orb;
                    check(!thread.isMutable() && !thread.isEmpty() && !thread.name.endsWith("+"), "SSH always constructs normal fixed tokens");
                }
                if (scenario == 0 || scenario == 3) {
                    check(AbstractDungeon.actionManager.cardQueue.isEmpty() && player.powers.isEmpty(),
                            "no spontaneous activation from construction or zero slots");
                } else if (scenario == 1) {
                    check(AbstractDungeon.actionManager.cardQueue.size() == 1, "4 threads in 3 slots evoke oldest once");
                    resolve(player, enemy, 1, true);
                    ThreadNetwork.forPlayer(player).triggerAllEndOfTurnEffects();
                    check(AbstractDungeon.actionManager.cardQueue.size() == 3, "upgraded SSH does not upgrade its threads");
                    resolve(player, enemy, 1, false);
                    resolve(player, enemy, 2, true);
                    resolve(player, enemy, 2, false);
                } else {
                    check(AbstractDungeon.actionManager.cardQueue.size() == 3, "each construction into full slots evokes once");
                    resolve(player, enemy, 4, true);
                    resolve(player, enemy, 1, false);
                    resolve(player, enemy, 2, false);
                    ThreadOrb removed = (ThreadOrb) player.orbs.get(0);
                    ThreadNetwork.forPlayer(player).destructThread(removed);
                    ThreadNetwork.forPlayer(player).destructThread(removed);
                    check(AbstractDungeon.actionManager.cardQueue.size() == 1, "explicit removal evokes once, repeated removal does not");
                    resolve(player, enemy, 2, true);
                }
            }
        } finally {
            AbstractDungeon.cardRewardScreen = savedScreen;
            AbstractDungeon.isScreenUp = savedScreenUp;
            player.maxOrbs = slots;
            player.orbs.clear();
            player.powers.clear();
            AbstractDungeon.actionManager = new GameActionManager();
        }
    }

    private static void testHashSalt(AbstractPlayer player, AbstractMonster enemy) throws Exception {
        CardRewardScreen savedScreen = AbstractDungeon.cardRewardScreen;
        boolean savedScreenUp = AbstractDungeon.isScreenUp;
        Random savedRandom = AbstractDungeon.cardRandomRng;
        try {
            MockChoiceScreen screen = ThreadCombatTest.bare(MockChoiceScreen.class);
            AbstractDungeon.cardRewardScreen = screen;
            AbstractDungeon.cardRandomRng = new Random(29L);
            player.orbs.clear();
            for (int[] picks : new int[][] {{0, 0, 0}, {1, 1, 1}, {0, 1, 0, 1, 0}}) {
                player.powers.clear();
                FocusPower focus = new FocusPower(player, 3);
                player.powers.add(focus);
                screen.openCount = 0;
                AbstractDungeon.isScreenUp = false;
                AbstractDungeon.actionManager = new GameActionManager();
                HashSalt card = new HashSalt();
                if (picks.length == 5) { card.upgrade(); card.upgrade(); }
                check(card.cost == 1 && !card.exhaust && card.rarity == AbstractCard.CardRarity.COMMON
                        && card.magicNumber == picks.length && card.type == AbstractCard.CardType.SKILL
                        && card.timesUpgraded == (picks.length == 5 ? 1 : 0), "Hash Salt base and upgrade settings");
                card.use(player, null);
                List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
                check(actions.size() == 1 && actions.get(0) instanceof CipherChoiceAction, "card starts one sequential choice action");
                int[] expected = {1, 1};
                for (int i = 0; i < picks.length; i++) {
                    focus.amount = i % 2 == 0 ? 3 : -9;
                    AbstractGameAction choose = actions.remove(0);
                    choose.update();
                    choose.update();
                    check(!choose.isDone && screen.openCount == i + 1 && screen.rewardGroup.size() == 2
                            && screen.prompt.endsWith("(" + (i + 1) + "/" + picks.length + ")"),
                            "exactly one non-skippable choice per activation");
                    check(screen.rewardGroup.get(0).damage == expected[0]
                            && screen.rewardGroup.get(1).block == expected[1], "next choice previews updated growth");
                    screen.discoveryCard = screen.rewardGroup.get(picks[i]);
                    AbstractDungeon.isScreenUp = false;
                    choose.update();
                    choose.update();
                    check(choose.isDone && screen.discoveryCard == null
                            && actions.size() == (i + 1 < picks.length ? 3 : 2), "chosen effect resolves only once");
                    AbstractGameAction output = actions.remove(0);
                    if (picks[i] == 0) {
                        check(output instanceof DamageAction && output.target == enemy, "Encryption selects a live random enemy");
                        DamageInfo info = ReflectionHacks.getPrivate(output, DamageAction.class, "info");
                        check(info.output == expected[0], "consecutive Encryption grows before the next choice");
                    } else {
                        check(output instanceof GainBlockAction && output.amount == expected[1], "Decryption output follows independent growth");
                    }
                    check(actions.get(0) instanceof ApplyPowerAction, "growth follows chosen effect");
                    applyGrowth(player, (ApplyPowerAction) actions.remove(0));
                    expected[picks[i]]++;
                    check(actions.isEmpty() || actions.get(0) instanceof CipherChoiceAction, "next prompt is queued after growth");
                    check(player.orbs.isEmpty() && AbstractDungeon.actionManager.cardQueue.isEmpty(),
                            "activation requires no threads and generates no extra card plays");
                }
                check(actions.isEmpty() && screen.openCount == picks.length, "stop at exactly 3 or 5 choices");
            }
            AbstractDungeon.actionManager.actions.clear();
            CipherChoiceAction cancelled = new CipherChoiceAction(player, 3, CipherChoiceAction.Mode.ACTIVATE);
            cancelled.update();
            screen.discoveryCard = null;
            AbstractDungeon.isScreenUp = false;
            cancelled.update();
            check(cancelled.isDone && AbstractDungeon.actionManager.actions.isEmpty(), "missing selection never chooses for player");

            CipherChoiceAction ended = new CipherChoiceAction(player, 3, CipherChoiceAction.Mode.ACTIVATE);
            enemy.isDying = true;
            int opens = screen.openCount;
            ended.update();
            check(ended.isDone && screen.openCount == opens, "no further choice after combat ends");
            enemy.isDying = false;
        } finally {
            AbstractDungeon.cardRewardScreen = savedScreen;
            AbstractDungeon.isScreenUp = savedScreenUp;
            AbstractDungeon.cardRandomRng = savedRandom;
            player.powers.clear();
            AbstractDungeon.actionManager = new GameActionManager();
        }
    }

    private static final class MockChoiceScreen extends CardRewardScreen {
        int openCount;
        String prompt;
        @Override public void customCombatOpen(ArrayList<AbstractCard> choices, String prompt, boolean skippable) {
            check(!skippable, "each activation requires a choice");
            this.rewardGroup = choices;
            this.discoveryCard = null;
            this.prompt = prompt;
            this.openCount++;
            AbstractDungeon.isScreenUp = true;
        }
    }

    private static void resolve(AbstractPlayer player, AbstractMonster enemy, int expected, boolean attack) {
        CardQueueItem queued = AbstractDungeon.actionManager.cardQueue.remove(0);
        AbstractCard token = queued.card;
        check(queued.randomTarget && token.purgeOnUse && token.freeToPlayOnce
                && token.rarity == AbstractCard.CardRarity.SPECIAL, "tokens follow native random-target free replay");
        token.calculateCardDamage(attack ? enemy : null);
        token.use(player, attack ? enemy : null);
        List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
        check(actions.size() == 2 && actions.get(1) instanceof ApplyPowerAction, "effect precedes exactly 1 growth");
        AbstractGameAction effect = actions.remove(0);
        if (attack) {
            check(effect instanceof DamageAction && effect.target == enemy, "damage targets chosen enemy");
            DamageInfo info = ReflectionHacks.getPrivate(effect, DamageAction.class, "info");
            check(info.output == expected, "damage reads most recent shared growth: " + expected + "/" + info.output);
        } else {
            check(effect instanceof GainBlockAction && effect.amount == expected, "block reads most recent shared growth");
        }
        ApplyPowerAction growth = (ApplyPowerAction) actions.remove(0);
        applyGrowth(player, growth);
    }

    private static void applyGrowth(AbstractPlayer player, ApplyPowerAction growth) {
        AbstractPower incoming = ReflectionHacks.getPrivate(growth, ApplyPowerAction.class, "powerToApply");
        check(incoming instanceof CipherGrowthPower && incoming.amount == 1 && growth.target == player,
                "growth belongs to player combat state");
        // Apply the native add/stack contract without graphical power-application effects.
        AbstractPower existing = player.getPower(incoming.ID);
        if (existing == null) { player.powers.add(incoming); incoming.onInitialApplication(); }
        else { existing.stackPower(incoming.amount); existing.updateDescription(); }
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}
