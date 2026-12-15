package Ptilopsis.threads;

import Ptilopsis.cards.BinarySearch;
import Ptilopsis.cards.ColdBoot;
import Ptilopsis.cards.Deadlock;
import Ptilopsis.cards.MaxHeap;
import Ptilopsis.cards.Memcpy;
import Ptilopsis.cards.MemoryGuard;
import Ptilopsis.cards.MergeSort;
import Ptilopsis.cards.ReadOnlyThread;
import Ptilopsis.powers.ClockSyncPower;
import Ptilopsis.threads.effects.OfflineThreadEffect;
import basemod.ReflectionHacks;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.evacipated.cardcrawl.modthespire.lib.SpireField;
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
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.ArtifactPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.GainStrengthPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.random.Random;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.stances.NeutralStance;
import com.megacrit.cardcrawl.vfx.TintEffect;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

final class SecondBlueCardBatchTest {
    private final ProbePlayer player;
    private final ProbeEnemy enemy;

    private SecondBlueCardBatchTest() throws InstantiationException {
        this.player = ThreadCombatTest.bare(ProbePlayer.class);
        this.player.isPlayer = true;
        this.player.currentHealth = this.player.maxHealth = 100;
        this.player.hb = new Hitbox(10, 10);
        this.player.powers = new ArrayList<>();
        this.player.relics = new ArrayList<>();
        this.player.blights = new ArrayList<>();
        this.player.orbs = new ArrayList<>();
        this.player.hand = new CardGroup(CardGroup.CardGroupType.HAND) {
            @Override public void refreshHandLayout() { }
        };
        this.player.drawPile = new CardGroup(CardGroup.CardGroupType.DRAW_PILE);
        this.player.discardPile = new CardGroup(CardGroup.CardGroupType.DISCARD_PILE);
        this.player.stance = new NeutralStance();

        this.enemy = ThreadCombatTest.bare(ProbeEnemy.class);
        this.enemy.currentHealth = this.enemy.maxHealth = 500;
        this.enemy.hb = new Hitbox(10, 10);
        this.enemy.tint = new TintEffect();
        this.enemy.powers = new ArrayList<>();
    }

    static void run() throws Exception {
        TextureRegion region = new TextureRegion(ImageMaster.WHITE_SQUARE_IMG);
        for (String icon : new String[]{"shackle", "strength"}) {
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
        SpireField<Set<ThreadCardPlayback>> savedOrigins = ThreadCardPlayback.Origin.ancestors;
        ThreadCardPlayback.Origin.ancestors = ThreadCombatTest.playbackOriginField();
        try {
            SecondBlueCardBatchTest test = new SecondBlueCardBatchTest();
            AbstractDungeon.player = test.player;
            AbstractDungeon.actionManager = new GameActionManager();
            AbstractDungeon.shuffleRng = new Random(25L);
            room.monsters = new MonsterGroup(test.enemy);
            room.souls = ThreadCombatTest.bare(ImmediateSouls.class);
            ReflectionHacks.setPrivate(room.souls, SoulGroup.class, "souls", new ArrayList<>());
            test.testBinarySearch();
            test.testMaxHeap();
            test.testMemcpy();
            test.testDeadlock();
            test.testColdBoot();
        } finally {
            ThreadCardPlayback.Origin.ancestors = savedOrigins;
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
        System.out.println("second_blue_card_batch_ok");
    }

    private void testBinarySearch() {
        BinarySearch search = new BinarySearch();
        checkCard(search, 1, AbstractCard.CardType.ATTACK, AbstractCard.CardTarget.ENEMY);
        AbstractCard cheapest = pileCard(3, 0);
        AbstractCard middle = pileCard(1, 1);
        AbstractCard highest = pileCard(2, 2);
        setPile(highest, cheapest, middle);
        play(search);
        equal(8, this.enemy.lastDamage, "base Binary Search damage");
        check(this.player.hand.group.equals(Collections.singletonList(cheapest)), "retrieve the exact lowest-cost card");
        check(this.player.drawPile.group.equals(Arrays.asList(highest, middle)), "unordered pile loses only the lowest-cost card");
        equal(0, this.player.energyGained, "removing the cheapest card may sort the pile but gives no reward");

        search.upgrade();
        setPile(highest, middle, cheapest);
        play(search);
        equal(11, this.enemy.lastDamage, "upgraded Binary Search damage");
        check(this.player.hand.group.equals(Arrays.asList(cheapest, middle)), "ordered pile retrieves and draws one more");
        check(this.player.drawPile.group.equals(Collections.singletonList(highest)), "ordered bonus leaves the most expensive card");
        equal(1, this.player.energyGained, "ordered bonus gives one energy");

        setPile();
        this.player.discardPile.addToTop(middle);
        play(search);
        check(this.player.hand.isEmpty() && this.player.discardPile.contains(middle),
                "empty draw pile does not trigger a bonus draw or reshuffle");
        equal(1, this.player.energyGained, "empty draw pile gives no bonus energy");

        setPile(highest, cheapest, middle);
        fillHand();
        play(search);
        equal(10, this.player.hand.size(), "targeted retrieval respects hand capacity");
        check(this.player.discardPile.contains(cheapest) && !this.player.drawPile.contains(cheapest),
                "a full hand sends the cheapest card to discard");
        equal(1, this.player.fullHandDialogs, "full hand uses the native retrieval dialog");
    }

    private void testMaxHeap() {
        MaxHeap heap = new MaxHeap();
        checkCard(heap, 1, AbstractCard.CardType.SKILL, AbstractCard.CardTarget.SELF);
        AbstractCard one = pileCard(1, 1);
        AbstractCard two = pileCard(2, 2);
        AbstractCard three = pileCard(3, 3);
        AbstractCard four = pileCard(2, 4);
        setPile(three, four, one, two);
        play(heap);
        check(this.player.hand.group.equals(Collections.singletonList(four)), "Max Heap draws the highest effective cost");
        equal(3, four.costForTurn, "base Max Heap discounts that draw by one");
        equal(2, four.cost, "Max Heap preserves the base cost");
        check(this.player.drawPile.group.equals(Arrays.asList(one, two, three)), "remaining cards are in descending draw order");

        this.player.currentBlock = 0;
        play(new MergeSort());
        equal(3, this.player.currentBlock, "Merge Sort counts every pair in the remaining descending pile");
        check(this.player.drawPile.group.equals(Arrays.asList(three, two, one)), "Merge Sort reverses the remaining draw order");

        heap.upgrade();
        equal(0, heap.cost, "upgraded Max Heap is free");
        setPile(three);
        play(heap);
        equal(1, three.costForTurn, "upgraded Max Heap discounts by two");
        setPile(one);
        play(heap);
        equal(0, one.costForTurn, "discount floors at zero");

        for (int cost : new int[]{-1, -2}) {
            AbstractCard special = pileCard(cost, cost);
            setPile(special);
            play(heap);
            check(this.player.hand.contains(special), "Max Heap can draw a special-cost card");
            equal(cost, special.costForTurn, "special cost is preserved");
        }

        setPile();
        AbstractCard reshuffled = pileCard(3, 3);
        this.player.discardPile.addToTop(reshuffled);
        play(heap);
        check(this.player.hand.contains(reshuffled), "Max Heap draws after a native reshuffle");
        equal(1, reshuffled.costForTurn, "discount follows the actual reshuffled card");

        setPile(two);
        fillHand();
        play(heap);
        check(this.player.drawPile.contains(two), "a blocked draw leaves the top card in the pile");
        equal(2, two.costForTurn, "a blocked draw cannot discount the top card");
        equal(1, reshuffled.costForTurn, "a blocked draw cannot discount a previous draw");
    }

    private void testMemcpy() {
        Memcpy memcpy = new Memcpy();
        checkCard(memcpy, 1, AbstractCard.CardType.ATTACK, AbstractCard.CardTarget.ENEMY);
        ThreadNetwork network = ThreadNetwork.forPlayer(this.player);
        this.player.powers.add(new ClockSyncPower(this.player, 3));
        setSlots(3);
        this.player.currentBlock = 0;
        play(new ReadOnlyThread());
        ThreadOrb original = (ThreadOrb) this.player.orbs.get(0);
        checkQueuedCards("Ptilopsis:CacheBarrier");
        AbstractDungeon.actionManager.cardQueue.clear();

        play(memcpy);
        equal(7, this.enemy.lastDamage, "base Memcpy damage");
        ThreadOrb fixedCopy = (ThreadOrb) this.player.orbs.get(1);
        check(original != fixedCopy && !fixedCopy.isMutable() && !fixedCopy.isEmpty(), "fixed copy enters a free slot");
        equal(6, this.player.currentBlock, "original and fixed copy each trigger Clock Sync");
        checkQueuedCards("Ptilopsis:CacheBarrier");
        AbstractDungeon.actionManager.cardQueue.clear();

        memcpy.upgrade();
        setSlots(2);
        network.createEmptyMutableSlot();
        ThreadOrb right = (ThreadOrb) this.player.orbs.get(0);
        play(new ReadOnlyThread());
        ThreadOrb left = (ThreadOrb) this.player.orbs.get(1);
        AbstractDungeon.actionManager.cardQueue.clear();
        play(memcpy);
        equal(10, this.enemy.lastDamage, "upgraded Memcpy damage");
        check(this.player.orbs.get(0) == right && this.player.orbs.get(1) != left && left.isEmpty(),
                "full slots destruct and replace the original leftmost thread");
        checkQueuedCards("Ptilopsis:WakeSignal", "Ptilopsis:CacheBarrier");
        equal(12, this.player.currentBlock, "full-slot copy also triggers Clock Sync once");
        AbstractDungeon.actionManager.cardQueue.clear();

        setSlots(2);
        AbstractCard stored = new MemoryGuard();
        stored.upgrade();
        stored.exhaust = true;
        OfflineThreadEffect mounted = new OfflineThreadEffect("Offline", Collections.singletonList(stored), 4);
        network.createEmptyMutableSlot();
        network.mountMutable(mounted);
        mounted.atEndOfTurn(this.player);
        check(mounted.isReplayPending(this.player), "source has an already queued replay");
        play(memcpy);
        ThreadOrb mutableCopy = (ThreadOrb) this.player.orbs.get(1);
        ThreadFunction copied = ReflectionHacks.getPrivate(mutableCopy, ThreadOrb.class, "function");
        check(mutableCopy.isMutable() && copied instanceof OfflineThreadEffect && copied != mounted,
                "copy preserves the mounted subtype in an independent mutable orb");
        check(!copied.isReplayPending(this.player), "copy begins with no queued replay");
        check(copied.makePreviewCards().get(0).exhaust, "copy preserves template Exhaust");
        network.destructThread((ThreadOrb) this.player.orbs.get(0));
        check(mounted.makePreviewCards().isEmpty(), "source destruction clears its stored template");
        AbstractDungeon.actionManager.cardQueue.clear();
        copied.atEndOfTurn(this.player);
        checkQueuedCards(MemoryGuard.ID);
        AbstractCard replay = AbstractDungeon.actionManager.cardQueue.get(0).card;
        check(replay != stored && replay.upgraded && replay.exhaust, "copy still replays its own upgraded template");
        equal(12, this.player.currentBlock, "mutable copies do not trigger Clock Sync");
        AbstractDungeon.actionManager.cardQueue.clear();

        setSlots(2);
        play(memcpy);
        equal(0, ThreadNetwork.threadCount(this.player), "Memcpy is safe without threads");
        network.createEmptyMutableSlot();
        play(memcpy);
        ThreadOrb emptyCopy = (ThreadOrb) this.player.orbs.get(1);
        check(emptyCopy.isMutable() && emptyCopy.isEmpty(), "an empty mutable thread is duplicated as empty");
        equal(12, this.player.currentBlock, "empty copies do not trigger Clock Sync");
    }

    private void testDeadlock() {
        Deadlock deadlock = new Deadlock();
        checkCard(deadlock, 2, AbstractCard.CardType.ATTACK, AbstractCard.CardTarget.ENEMY);
        this.enemy.setIntentBaseDmg(8);
        this.enemy.intent = AbstractMonster.Intent.ATTACK_DEBUFF;
        this.enemy.powers.add(new StrengthPower(this.enemy, 1));
        play(deadlock);
        equal(12, this.enemy.lastDamage, "base Deadlock damage");
        equal(2, stacks(this.enemy, WeakPower.POWER_ID), "base Weak");
        equal(2, stacks(this.enemy, VulnerablePower.POWER_ID), "base Vulnerable");
        equal(-3, stacks(this.enemy, StrengthPower.POWER_ID), "attacking enemy loses four Strength");
        AbstractPower restoration = this.enemy.getPower(GainStrengthPower.POWER_ID);
        equal(4, restoration.amount, "temporary loss queues matching restoration");
        restoration.atEndOfTurn(false);
        drainActions();
        equal(1, stacks(this.enemy, StrengthPower.POWER_ID), "end of turn restores original Strength");
        equal(0, stacks(this.enemy, GainStrengthPower.POWER_ID), "temporary restoration clears at end of turn");

        deadlock.upgrade();
        this.enemy.powers.clear();
        play(deadlock);
        equal(16, this.enemy.lastDamage, "upgraded Deadlock damage");
        equal(3, stacks(this.enemy, WeakPower.POWER_ID), "upgraded Weak");
        equal(3, stacks(this.enemy, VulnerablePower.POWER_ID), "upgraded Vulnerable");
        equal(-6, stacks(this.enemy, StrengthPower.POWER_ID), "upgrade lowers Strength by six");
        equal(6, stacks(this.enemy, GainStrengthPower.POWER_ID), "upgrade restores six Strength");

        for (int artifact : new int[]{2, 3}) {
            this.enemy.powers.clear();
            this.enemy.powers.add(new ArtifactPower(this.enemy, artifact));
            play(deadlock);
            equal(0, stacks(this.enemy, WeakPower.POWER_ID), "Artifact absorbs Weak");
            equal(0, stacks(this.enemy, VulnerablePower.POWER_ID), "Artifact absorbs Vulnerable");
            equal(0, stacks(this.enemy, ArtifactPower.POWER_ID), "each attempted debuff consumes Artifact in order");
            equal(artifact == 2 ? -6 : 0, stacks(this.enemy, StrengthPower.POWER_ID), "only remaining Artifact blocks Strength loss");
            equal(artifact == 2 ? 6 : 0, stacks(this.enemy, GainStrengthPower.POWER_ID), "blocked loss never grants Strength later");
        }

        this.enemy.powers.clear();
        this.enemy.setIntentBaseDmg(-1);
        this.enemy.intent = AbstractMonster.Intent.DEFEND;
        play(deadlock);
        equal(3, stacks(this.enemy, WeakPower.POWER_ID), "defending enemy still receives Weak");
        equal(3, stacks(this.enemy, VulnerablePower.POWER_ID), "defending enemy still receives Vulnerable");
        equal(0, stacks(this.enemy, StrengthPower.POWER_ID), "defending enemy loses no Strength");
        equal(0, stacks(this.enemy, GainStrengthPower.POWER_ID), "defending enemy receives no restoration");
        this.enemy.powers.clear();
    }

    private void testColdBoot() {
        ColdBoot coldBoot = new ColdBoot();
        checkCard(coldBoot, 0, AbstractCard.CardType.SKILL, AbstractCard.CardTarget.SELF);
        for (int focus = 1; focus <= 2; focus++) {
            this.player.powers.clear();
            setSlots(2);
            check(coldBoot.cost == 0 && coldBoot.isInnate && coldBoot.exhaust, "Cold Boot stays free, Innate, and Exhaust");
            play(coldBoot);
            equal(focus, stacks(this.player, FocusPower.POWER_ID), "Cold Boot grants Focus");
            equal(1, ThreadNetwork.threadCount(this.player), "Cold Boot constructs one thread");
            ThreadOrb slot = (ThreadOrb) this.player.orbs.get(0);
            check(slot.isMutable() && slot.isEmpty(), "Cold Boot constructs an empty mutable thread");
            coldBoot.upgrade();
        }
    }

    private void checkCard(AbstractCard card, int cost, AbstractCard.CardType type, AbstractCard.CardTarget target) {
        check(card.cost == cost && card.type == type && card.target == target && card.rarity == AbstractCard.CardRarity.UNCOMMON,
                card.name + " has the requested cost, type, target, and rarity");
        check(!this.player.getStartingDeck().contains(card.cardID), card.name + " is absent from the starting deck");
    }

    private void play(AbstractCard card) {
        AbstractMonster target = card.target == AbstractCard.CardTarget.ENEMY ? this.enemy : null;
        card.calculateCardDamage(target);
        card.use(this.player, target);
        drainActions();
    }

    private void setPile(AbstractCard... bottomToTop) {
        this.player.hand.clear();
        this.player.drawPile.clear();
        this.player.discardPile.clear();
        this.player.drawPile.group.addAll(Arrays.asList(bottomToTop));
    }

    private void fillHand() {
        for (int slot = 0; slot < 10; slot++) {
            this.player.hand.addToTop(new MemoryGuard());
        }
    }

    private void setSlots(int slots) {
        this.player.maxOrbs = slots;
        this.player.orbs.clear();
        for (int index = 0; index < slots; index++) {
            this.player.orbs.add(new EmptyOrbSlot());
        }
    }

    private static AbstractCard pileCard(int cost, int turnCost) {
        AbstractCard card = new MemoryGuard();
        card.cost = cost;
        card.costForTurn = turnCost;
        return card;
    }

    private static void drainActions() {
        List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
        int budget = 300;
        while (!actions.isEmpty()) {
            AbstractGameAction action = actions.remove(0);
            while (!action.isDone && budget-- > 0) {
                action.update();
            }
            check(action.isDone, "native combat action queue finishes");
        }
    }

    private static void checkQueuedCards(String... expectedIds) {
        List<String> ids = new ArrayList<>();
        AbstractDungeon.actionManager.cardQueue.forEach(item -> ids.add(item.card.cardID));
        check(ids.equals(Arrays.asList(expectedIds)), "expected queued cards " + Arrays.toString(expectedIds) + ", got " + ids);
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

    private static final class ProbePlayer extends ThreadCombatTest.ProbeOrbPlayer {
        int energyGained;
        int fullHandDialogs;
        @Override public void draw() {
            draw(1);
            onCardDrawOrDiscard();
        }
        @Override public void gainEnergy(int amount) { this.energyGained += amount; }
        @Override public void createHandIsFullDialog() { this.fullHandDialogs++; }
        @Override public void addBlock(int amount) { this.currentBlock += amount; }
    }

    private static final class ImmediateSouls extends SoulGroup {
        @Override public void shuffle(AbstractCard card, boolean invisible) {
            AbstractDungeon.player.drawPile.addToTop(card);
        }
        @Override public void discard(AbstractCard card) {
            AbstractDungeon.player.discardPile.addToTop(card);
        }
    }

    private static final class ProbeEnemy extends JawWorm {
        int lastDamage;
        private ProbeEnemy() { super(0, 0); }
        @Override public void applyPowers() { }
        @Override public void damage(DamageInfo info) {
            this.lastDamage = info.output;
            this.currentHealth -= info.output;
        }
    }
}
