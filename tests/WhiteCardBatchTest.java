package Ptilopsis.threads;

import Ptilopsis.cards.BubbleSort;
import Ptilopsis.cards.Checksum;
import Ptilopsis.cards.MemoryGuard;
import Ptilopsis.cards.MonotonicStack;
import Ptilopsis.cards.QuickSort;
import Ptilopsis.cards.SignalJam;
import Ptilopsis.powers.AsymmetricEncryptionPower;
import Ptilopsis.powers.CipherGrowthPower.Kind;
import basemod.ReflectionHacks;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.cards.SoulGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.TipTracker;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.MonsterGroup;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.ArtifactPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.NoDrawPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.random.Random;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.stances.NeutralStance;
import com.megacrit.cardcrawl.vfx.TintEffect;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class WhiteCardBatchTest {
    private final ProbePlayer player;
    private final ProbeEnemy enemy;
    private final ProbeDrawPile drawPile = new ProbeDrawPile();

    private WhiteCardBatchTest() throws Exception {
        this.player = ThreadCombatTest.bare(ProbePlayer.class);
        this.player.isPlayer = true;
        this.player.currentHealth = this.player.maxHealth = 100;
        this.player.hb = new Hitbox(10, 10);
        this.player.powers = new ArrayList<>();
        this.player.relics = new ArrayList<>();
        this.player.blights = new ArrayList<>();
        this.player.orbs = new ArrayList<>();
        this.player.hand = new CardGroup(CardGroup.CardGroupType.HAND);
        this.player.drawPile = this.drawPile;
        this.player.discardPile = new CardGroup(CardGroup.CardGroupType.DISCARD_PILE);
        this.player.stance = new NeutralStance();
        this.player.blockGains = new ArrayList<>();
        this.enemy = enemy();
    }

    static void run() throws Exception {
        for (String icon : new String[]{"weak", "noDraw"}) {
            TextureRegion region = new TextureRegion(ImageMaster.WHITE_SQUARE_IMG);
            AbstractPower.atlas.addRegion("48/" + icon, region);
            AbstractPower.atlas.addRegion("128/" + icon, region);
        }
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        MonsterGroup savedMonsters = room.monsters;
        SoulGroup savedSouls = room.souls;
        AbstractPlayer savedPlayer = AbstractDungeon.player;
        GameActionManager savedActions = AbstractDungeon.actionManager;
        Random savedShuffleRng = AbstractDungeon.shuffleRng;
        List<AbstractCard> savedDrawHistory = new ArrayList<>(DrawCardAction.drawnCards);
        Boolean savedShuffleTip = TipTracker.tips.put("SHUFFLE_TIP", true);
        try {
            WhiteCardBatchTest test = new WhiteCardBatchTest();
            AbstractDungeon.player = test.player;
            AbstractDungeon.actionManager = new GameActionManager();
            AbstractDungeon.shuffleRng = new Random(17L);
            room.monsters = new MonsterGroup(test.enemy);
            room.souls = ThreadCombatTest.bare(ImmediateShuffle.class);
            ReflectionHacks.setPrivate(room.souls, SoulGroup.class, "souls", new ArrayList<>());
            test.testQuickSort();
            test.testBubbleSort();
            test.testMonotonicStack();
            test.testChecksum();
            test.testSignalJam();
        } finally {
            room.monsters = savedMonsters;
            room.souls = savedSouls;
            AbstractDungeon.player = savedPlayer;
            AbstractDungeon.actionManager = savedActions;
            AbstractDungeon.shuffleRng = savedShuffleRng;
            DrawCardAction.drawnCards.clear();
            DrawCardAction.drawnCards.addAll(savedDrawHistory);
            if (savedShuffleTip == null) {
                TipTracker.tips.remove("SHUFFLE_TIP");
            } else {
                TipTracker.tips.put("SHUFFLE_TIP", savedShuffleTip);
            }
        }
        System.out.println("white_card_batch_ok");
    }

    private void testQuickSort() {
        QuickSort card = new QuickSort();
        checkCard(card, AbstractCard.CardType.ATTACK, AbstractCard.CardTarget.ENEMY);
        AbstractCard unplayable = pileCard(-2, -2);
        AbstractCard xCost = pileCard(-1, -1);
        AbstractCard equal = pileCard(3, 3);
        AbstractCard discounted = pileCard(4, 1);
        AbstractCard fallback = pileCard(4, -1);
        AbstractCard low = pileCard(2, 2);
        AbstractCard pivot = pileCard(3, 3);
        setPile(unplayable, xCost, equal, discounted, fallback, low, pivot);
        play(card);
        check(this.drawPile.getTopCard() == pivot && this.drawPile.refreshes == 0, "partition waits for the action queue");
        drainActions();
        equal(3, this.enemy.lastDamage, "base Quick Sort hit");
        check(this.drawPile.group.equals(Arrays.asList(unplayable, xCost, equal, fallback, pivot, discounted)),
                "the whole pile partitions stably with discounted, fallback, X and unplayable costs");
        check(this.player.hand.group.equals(Arrays.asList(low)), "draw the first card moved above the pivot");
        equal(1, this.drawPile.refreshes, "refresh pile powers after partitioning");

        setPile();
        card.upgrade();
        play(card);
        drainActions();
        equal(5, this.enemy.lastDamage, "upgraded Quick Sort hit");
        check(this.player.hand.isEmpty(), "Quick Sort can draw from two empty piles");
        this.player.discardPile.addToTop(low);
        play(card);
        drainActions();
        check(this.player.discardPile.isEmpty() && this.player.hand.group.equals(Arrays.asList(low)),
                "Quick Sort delegates an empty-pile draw to the native reshuffle");
    }

    private void testBubbleSort() {
        BubbleSort card = new BubbleSort();
        checkCard(card, AbstractCard.CardType.ATTACK, AbstractCard.CardTarget.ENEMY);
        AbstractCard bottom = pileCard(0, 0);
        AbstractCard belowWindow = pileCard(7, 7);
        AbstractCard zero = pileCard(0, 0);
        AbstractCard two = pileCard(2, 2);
        AbstractCard one = pileCard(1, 1);
        AbstractCard three = pileCard(3, 3);
        setPile(bottom, belowWindow, zero, two, one, three);
        List<AbstractCard> originalOrder = new ArrayList<>(this.drawPile.group);
        card.applyPowers();
        card.calculateCardDamage(this.enemy);
        equal(3, card.damage, "the pre-play preview excludes inversions");
        play(card);
        check(this.drawPile.group.equals(originalOrder), "preview and use leave the pile intact until settlement");
        this.player.powers.add(new StrengthPower(this.player, 3));
        this.player.powers.add(new WeakPower(this.player, 1, false));
        this.enemy.powers.add(new VulnerablePower(this.enemy, 1, false));
        int hits = this.enemy.hits;
        drainActions();
        equal(hits + 1, this.enemy.hits, "Bubble Sort makes one hit");
        equal(12, this.enemy.lastDamage, "(3 + 1 * 5 inversions + 3 Strength) * Weak * Vulnerable");
        check(this.drawPile.group.equals(Arrays.asList(bottom, belowWindow, three, two, one, zero)),
                "positions below the selected window stay fixed");
        equal(3, card.baseDamage, "Bubble Sort restores base damage");
        equal(3, card.damage, "Bubble Sort restores the preview damage");
        check(!card.isDamageModified, "Bubble Sort restores the preview flag");

        this.player.powers.clear();
        this.enemy.powers.clear();
        play(card);
        drainActions();
        equal(3, this.enemy.lastDamage, "zero inversions deals only the base damage");

        card.upgrade();
        setPile(pileCard(4, 4), pileCard(5, 5), three, two, one, zero);
        play(card);
        drainActions();
        equal(5, this.enemy.lastDamage, "upgraded Bubble Sort counts the inversion across the extra 2 cards");
        equal(4, card.baseDamage, "upgraded base damage is restored");
    }

    private void testMonotonicStack() {
        MonotonicStack card = new MonotonicStack();
        checkCard(card, AbstractCard.CardType.ATTACK, AbstractCard.CardTarget.ENEMY);
        AbstractCard first = pileCard(5, 0);
        AbstractCard second = pileCard(0, 0);
        AbstractCard third = pileCard(1, -1);
        AbstractCard fourth = pileCard(-1, -1);
        AbstractCard fifth = pileCard(-2, -2);
        setPile(fifth, fourth, third, second, first);
        play(card);
        drainActions();
        equal(3, this.enemy.lastDamage, "base Monotonic Stack hit");
        check(this.player.hand.group.equals(Arrays.asList(first, second, third)), "base draws 1 + 2, including ties");

        card.upgrade();
        setPile(fifth, fourth, third, second, first);
        play(card);
        drainActions();
        equal(4, this.enemy.lastDamage, "upgraded Monotonic Stack hit");
        check(this.player.hand.group.equals(Arrays.asList(first, second, third, fourth)), "upgraded draws 1 + 3");
        check(this.drawPile.getTopCard() == fifth, "stop at the limit even if the next cost is high enough");

        setPile(fourth, second, third);
        play(card);
        drainActions();
        check(this.player.hand.group.equals(Arrays.asList(third)) && this.drawPile.getTopCard() == second,
                "the first lower-cost card stays in the draw pile");

        setPile();
        play(card);
        drainActions();
        check(this.player.hand.isEmpty(), "empty piles safely end the initial draw");
        this.player.discardPile.addToTop(third);
        play(card);
        drainActions();
        check(this.player.hand.group.equals(Arrays.asList(third)), "the initial draw uses a native reshuffle");

        setPile(first);
        this.player.discardPile.addToTop(fourth);
        play(card);
        drainActions();
        check(this.player.hand.group.equals(Arrays.asList(first)) && this.player.discardPile.getTopCard() == fourth,
                "continuations stop at an empty draw pile");

        setPile(third, second, first);
        for (int i = 0; i < 9; i++) {
            this.player.hand.addToTop(pileCard(1, 1));
        }
        play(card);
        drainActions();
        equal(10, this.player.hand.size(), "the first draw fills the last open hand slot");
        check(this.drawPile.group.equals(Arrays.asList(third, second)), "a full hand leaves following cards in place");
        play(card);
        drainActions();
        check(this.drawPile.group.equals(Arrays.asList(third, second)), "starting with a full hand draws nothing");

        setPile(third, second, first);
        this.player.powers.add(new NoDrawPower(this.player));
        DrawCardAction.drawnCards.add(first);
        play(card);
        drainActions();
        check(this.player.hand.isEmpty() && this.drawPile.getTopCard() == first,
                "No Draw clears stale draw history and reaches no continuation");
        this.player.powers.clear();
    }

    private void testChecksum() {
        setPile();
        Checksum card = new Checksum();
        checkCard(card, AbstractCard.CardType.SKILL, AbstractCard.CardTarget.SELF);
        FocusPower focus = new FocusPower(this.player, 6);
        this.player.powers.add(focus);
        this.player.powers.add(new AsymmetricEncryptionPower(this.player));
        play(card);
        drainActions();
        check(this.player.blockGains.equals(Arrays.asList(3, 1)), "base Checksum grants block and 1 direct Decryption");
        equal(2, stacks(this.player, Kind.DECRYPTION.powerId()), "base Checksum sets Decryption value to 2");
        AbstractPower growth = this.player.getPower(Kind.DECRYPTION.powerId());
        this.player.powers.remove(growth);
        this.player.blockGains.clear();

        focus.amount = -6;
        card.upgrade();
        play(card);
        drainActions();
        check(this.player.blockGains.equals(Arrays.asList(5, 1, 2)),
                "upgraded Checksum grows between activations and ignores Focus and Asymmetric Encryption");
        equal(3, stacks(this.player, Kind.DECRYPTION.powerId()), "upgraded Checksum sets Decryption value to 3");
        equal(0, stacks(this.player, Kind.ENCRYPTION.powerId()), "Decryption leaves Encryption untouched");
        check(this.player.orbs.isEmpty() && AbstractDungeon.actionManager.cardQueue.isEmpty(),
                "direct activation needs no thread and adds no card play");
        this.player.powers.clear();
    }

    private void testSignalJam() throws Exception {
        SignalJam card = new SignalJam();
        checkCard(card, AbstractCard.CardType.SKILL, AbstractCard.CardTarget.ALL_ENEMY);
        ProbeEnemy other = enemy();
        ProbeEnemy shielded = enemy();
        ProbeEnemy inactive = enemy();
        inactive.halfDead = true;
        AbstractDungeon.getCurrRoom().monsters = new MonsterGroup(new AbstractMonster[]{this.enemy, other, shielded, inactive});
        for (int weak = 1; weak <= 2; weak++) {
            this.player.blockGains.clear();
            this.enemy.powers.clear();
            other.powers.clear();
            shielded.powers.add(new ArtifactPower(shielded, 1));
            play(card);
            drainActions();
            check(this.player.blockGains.equals(Arrays.asList(weak == 1 ? 3 : 5)), "Signal Jam grants block once");
            equal(weak, stacks(this.enemy, WeakPower.POWER_ID), "Signal Jam Weak on the first enemy");
            equal(weak, stacks(other, WeakPower.POWER_ID), "Signal Jam Weak on the second enemy");
            equal(0, stacks(shielded, WeakPower.POWER_ID), "Artifact negates Weak");
            equal(0, stacks(shielded, ArtifactPower.POWER_ID), "Artifact is consumed");
            equal(0, stacks(inactive, WeakPower.POWER_ID), "temporarily defeated enemies are excluded");
            card.upgrade();
        }
    }

    private void checkCard(AbstractCard card, AbstractCard.CardType type, AbstractCard.CardTarget target) {
        check(card.cost == 1 && card.type == type && card.target == target && card.rarity == AbstractCard.CardRarity.COMMON,
                card.name + " has the requested cost, type, target and rarity");
        check(!this.player.getStartingDeck().contains(card.cardID), card.name + " is absent from the starting deck");
    }

    private void play(AbstractCard card) {
        AbstractMonster target = card.target == AbstractCard.CardTarget.ENEMY ? this.enemy : null;
        card.calculateCardDamage(target);
        card.use(this.player, target);
    }

    private void setPile(AbstractCard... bottomToTop) {
        this.player.hand.clear();
        this.player.discardPile.clear();
        this.drawPile.clear();
        this.drawPile.group.addAll(Arrays.asList(bottomToTop));
    }

    private static AbstractCard pileCard(int baseCost, int turnCost) {
        AbstractCard card = new MemoryGuard();
        card.cost = baseCost;
        card.costForTurn = turnCost;
        return card;
    }

    private static ProbeEnemy enemy() throws Exception {
        ProbeEnemy enemy = ThreadCombatTest.bare(ProbeEnemy.class);
        enemy.hb = new Hitbox(10, 10);
        enemy.tint = new TintEffect();
        enemy.powers = new ArrayList<>();
        enemy.currentHealth = enemy.maxHealth = 300;
        return enemy;
    }

    private static void drainActions() {
        List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
        int budget = 300;
        while (!actions.isEmpty()) {
            AbstractGameAction action = actions.remove(0);
            while (!action.isDone && budget-- > 0) {
                action.update();
            }
            check(action.isDone, "action queue must finish");
        }
    }

    private static int stacks(AbstractCreature owner, String id) {
        AbstractPower power = owner.getPower(id);
        return power == null ? 0 : power.amount;
    }

    private static void equal(int expected, int actual, String label) {
        check(expected == actual, label + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class ProbeDrawPile extends CardGroup {
        int refreshes;
        ProbeDrawPile() { super(CardGroupType.DRAW_PILE); }
        @Override public void applyPowers() {
            this.refreshes++;
            super.applyPowers();
        }
    }

    private static final class ProbePlayer extends ThreadCombatTest.ProbeOrbPlayer {
        List<Integer> blockGains;
        @Override public void draw() {
            draw(1);
            onCardDrawOrDiscard();
        }
        @Override public void createHandIsFullDialog() { }
        @Override public void addBlock(int amount) {
            this.blockGains.add(amount);
            this.currentBlock += amount;
        }
    }

    private static final class ImmediateShuffle extends SoulGroup {
        @Override public void shuffle(AbstractCard card, boolean invisible) {
            // Finish each card's shuffle animation immediately in the headless room.
            AbstractDungeon.player.drawPile.addToTop(card);
        }
    }

    private static final class ProbeEnemy extends JawWorm {
        int hits;
        int lastDamage;
        private ProbeEnemy() { super(0, 0); }
        @Override public void applyPowers() { }
        @Override public void damage(DamageInfo info) {
            this.hits++;
            this.lastDamage = info.output;
            this.currentHealth -= info.output;
        }
    }
}
