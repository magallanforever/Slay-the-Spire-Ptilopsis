package Ptilopsis.threads;

import Ptilopsis.cards.EmergencyOverload;
import Ptilopsis.cards.Magallan;
import Ptilopsis.cards.MemoryGuard;
import Ptilopsis.cards.MemoryExpansion;
import Ptilopsis.cards.MemoryCheck;
import Ptilopsis.patches.ThreadOrbPatches;
import Ptilopsis.threads.effects.EmergencyOverloadThreadEffect;
import Ptilopsis.threads.effects.OfflineThreadEffect;
import Ptilopsis.ui.ThreadPreview;
import basemod.ReflectionHacks;
import com.evacipated.cardcrawl.modthespire.lib.SpireField;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.DiscardAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.powers.DexterityPower;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

final class ThreadExpansionTest {
    static void run(AbstractPlayer player) throws Exception {
        List<AbstractMonster> saved = new ArrayList<>(AbstractDungeon.getMonsters().monsters);
        SpireField<Set<ThreadCardPlayback>> original = ThreadCardPlayback.Origin.ancestors;
        ThreadCardPlayback.Origin.ancestors = ThreadCombatTest.playbackOriginField();
        try {
            AbstractDungeon.getMonsters().monsters.clear();
            AbstractDungeon.getMonsters().monsters.add(enemy());
            AbstractDungeon.getMonsters().monsters.add(enemy());
            testExpansion(player);
            testMemoryCheck(player);
            testOverload(player);
            testOfflineLifetime(player);
        } finally {
            ThreadCardPlayback.Origin.ancestors = original;
            AbstractDungeon.getMonsters().monsters.clear();
            AbstractDungeon.getMonsters().monsters.addAll(saved);
            player.orbs.clear();
            player.powers.clear();
            player.cardInUse = null;
            AbstractDungeon.actionManager = new GameActionManager();
        }
        System.out.println("thread_expansion_ok");
    }

    private static void testOfflineLifetime(AbstractPlayer player) {
        for (AbstractCard payload : new AbstractCard[] {new Magallan(), new MemoryCheck(), new MemoryGuard()}) {
            reset(player, 1);
            OfflineThreadEffect function = new OfflineThreadEffect("Offline",
                    java.util.Arrays.asList(payload, new MemoryGuard()), 4);
            ThreadNetwork network = ThreadNetwork.forPlayer(player);
            network.installReadOnly(function);
            ThreadOrb orb = (ThreadOrb) player.orbs.get(0);
            GameActionManager manager = AbstractDungeon.actionManager;
            network.triggerAllEndOfTurnEffects();
            check(manager.cardQueue.size() == 2, "additional playback queues the whole group");
            manager.cardQueue.clear();
            orb.update();
            check(player.orbs.get(0) == orb, "Protocol Concurrency does not expire Offline");

            orb.onEndOfTurn();
            check(manager.cardQueue.size() == 2 && manager.cardQueue.remove(0).card.cardID.equals(payload.cardID),
                    "Offline replays the selected cards in order");
            orb.update();
            check(player.orbs.get(0) == orb, "second queued card prevents early destruction");
            player.cardInUse = manager.cardQueue.remove(0).card;
            orb.update();
            check(player.orbs.get(0) == orb && manager.cardQueue.isEmpty(), "wait for the last card in use");
            player.cardInUse = null;
            orb.update();
            if (payload instanceof MemoryGuard) {
                check(player.orbs.get(0) == orb && manager.cardQueue.isEmpty(), "ordinary cards persist");
                orb.onEndOfTurn();
                check(manager.cardQueue.size() == 2, "ordinary cards replay again next turn");
            } else {
                check(player.orbs.get(0) instanceof EmptyOrbSlot && function.makePreviewCards().isEmpty(),
                        "Power or Exhaust expires the whole fixed thread");
                network.triggerAllEndOfTurnEffects();
                check(manager.cardQueue.size() == 1, "only the destruction effect remains");
                AbstractCard guard = manager.cardQueue.remove(0).card;
                guard.use(player, null);
                assertBlock(4, 1);
            }
        }
    }

    private static void testMemoryCheck(AbstractPlayer player) {
        for (boolean upgraded : new boolean[] {false, true}) {
            MemoryCheck card = new MemoryCheck();
            if (upgraded) {
                card.upgrade();
                card.upgrade();
            }
            int gain = upgraded ? 2 : 1;
            check(card.cost == 2 && card.type == AbstractCard.CardType.POWER
                    && card.rarity == AbstractCard.CardRarity.UNCOMMON
                    && card.magicNumber == gain && !card.exhaust
                    && card.timesUpgraded == (upgraded ? 1 : 0), "Memory Check card settings");
            for (int startingSlots : new int[] {0, 3, 10}) {
                reset(player, startingSlots);
                List<Counter> oldThreads = new ArrayList<>();
                for (int i = 0; i < startingSlots; i++) {
                    Counter old = new Counter();
                    oldThreads.add(old);
                    player.orbs.set(i, new ThreadOrb(false, old));
                }
                card.use(player, null);
                drainActions();
                int expectedSlots = Math.min(10, startingSlots + gain);
                check(player.maxOrbs == expectedSlots && player.orbs.size() == expectedSlots,
                        "Memory Check uses native slot gain and maximum");
                check(ThreadNetwork.threadCount(player) == expectedSlots, "new slots are occupied");
                int evicted = 0;
                for (Counter old : oldThreads) { evicted += old.destructs; }
                check(evicted == Math.min(startingSlots, startingSlots + 2 - expectedSlots),
                        "gain slots before channeling; only unavoidable overflow destructs old threads");
                for (int i = Math.max(0, expectedSlots - 2); i < expectedSlots; i++) {
                    ThreadOrb orb = (ThreadOrb) player.orbs.get(i);
                    check(orb.isMutable() && orb.isEmpty(), "construct empty mutable threads at queue end");
                }
            }
        }
    }

    private static void testExpansion(AbstractPlayer player) {
        MemoryExpansion card = new MemoryExpansion();
        check(card.cost == 1 && card.exhaust && card.rarity == AbstractCard.CardRarity.UNCOMMON,
                "Memory Fragmentation base settings");
        reset(player, 3);
        card.use(player, null);
        drainActions();
        check(player.maxOrbs == 2 && player.orbs.size() == 2
                && ThreadNetwork.threadCount(player) == 1, "lose a slot before creating the thread");
        check(((ThreadOrb) player.orbs.get(0)).isMutable()
                && ((ThreadOrb) player.orbs.get(0)).isEmpty(), "create an empty mutable thread");

        reset(player, 3);
        Counter first = new Counter();
        Counter last = new Counter();
        ThreadOrb middle = new ThreadOrb(true);
        player.orbs.set(0, new ThreadOrb(false, first));
        player.orbs.set(1, middle);
        player.orbs.set(2, new ThreadOrb(false, last));
        card.use(player, null);
        drainActions();
        check(last.destructs == 1 && first.destructs == 1,
                "slot loss removes the last slot; full-channel evicts the oldest exactly once");
        check(player.orbs.get(0) == middle && player.maxOrbs == 2,
                "surviving thread retains queue order");

        reset(player, 1);
        Counter only = new Counter();
        player.orbs.set(0, new ThreadOrb(false, only));
        card.use(player, null);
        drainActions();
        check(player.maxOrbs == 0 && player.orbs.isEmpty() && only.destructs == 1,
                "losing the last slot destructs its thread without creating an impossible orb");
        card.use(player, null);
        drainActions();
        check(player.maxOrbs == 0 && player.orbs.isEmpty(), "zero slots cannot become negative");
        card.upgrade();
        card.upgrade();
        check(card.cost == 0 && !card.exhaust && card.timesUpgraded == 1, "upgrade removes Exhaust and costs 0");
        check(!ThreadCardPlayback.copyTemplate(card).exhaust, "upgraded thread copy retains non-Exhaust");
    }

    private static void testOverload(AbstractPlayer player) {
        reset(player, 3);
        EmergencyOverload card = new EmergencyOverload();
        check(card.cost == 1 && card.exhaust && card.baseBlock == 15
                && card.rarity == AbstractCard.CardRarity.UNCOMMON, "Emergency Overload base settings");
        card.use(player, null);
        drainActions();
        ThreadOrb orb = (ThreadOrb) player.orbs.get(0);
        check(!orb.isMutable(), "overload creates a fixed thread");
        AbstractCard guard = AbstractDungeon.actionManager.cardQueue.remove(0).card;
        guard.applyPowers();
        guard.use(player, null);
        assertBlock(30, 2);
        player.powers.add(new DexterityPower(player, 2));
        guard.applyPowers();
        guard.use(player, null);
        assertBlock(34, 2);
        player.powers.clear();

        AbstractMonster excluded = AbstractDungeon.getMonsters().monsters.get(1);
        excluded.halfDead = true;
        guard.applyPowers();
        guard.use(player, null);
        assertBlock(15, 1);
        excluded.halfDead = false;
        card.upgrade();
        check(card.baseBlock == 20 && card.cost == 1 && card.exhaust, "upgrade changes only block");
        EmergencyOverloadThreadEffect effect = new EmergencyOverloadThreadEffect("overload+", 20);
        AbstractCard upgradedGuard = effect.makeConstructPreviewCards().get(0);
        upgradedGuard.applyPowers();
        upgradedGuard.use(player, null);
        assertBlock(40, 2);

        String tip = new ThreadPreview(effect, false).makeTips(0).get(0).body;
        check(tip.contains("#y20") && tip.contains("3rd card") && tip.contains("Draw 2 cards")
                && !tip.contains("At turn end"), "preview shows all phases with the correct event timing");
        check(AbstractDungeon.actionManager.cardQueue.isEmpty(), "preview has no combat side effects");

        // Third means the turn's absolute 3rd play, not every multiple of 3 or 3 plays after installation.
        for (int i = 1; i <= 6; i++) {
            AbstractDungeon.actionManager.cardsPlayedThisTurn.add(card);
            ThreadOrbPatches.PlayCard.Prefix(player, card);
        }
        check(AbstractDungeon.actionManager.cardQueue.size() == 1, "only the third play triggers discard");
        AbstractCard discard = AbstractDungeon.actionManager.cardQueue.remove(0).card;
        discard.use(player, null);
        AbstractGameAction action = AbstractDungeon.actionManager.actions.remove(0);
        check(action instanceof DiscardAction && action.amount == 1
                && (Boolean) ReflectionHacks.getPrivate(action, DiscardAction.class, "isRandom"),
                "discard is random and discards 1");

        AbstractDungeon.actionManager.cardsPlayedThisTurn.clear();
        AbstractDungeon.actionManager.cardsPlayedThisTurn.addAll(Collections.nCopies(3, guard));
        player.cardInUse = guard;
        ThreadOrbPatches.PlayCard.Prefix(player, guard);
        check(AbstractDungeon.actionManager.cardQueue.size() == 1,
                "a thread's own construction card can be the next turn's third play");
        AbstractDungeon.actionManager.cardQueue.clear();
        player.cardInUse = null;
        orb.onEndOfTurn();
        orb.triggerEndOfTurnEffect(player);
        check(AbstractDungeon.actionManager.cardQueue.isEmpty(), "turn-end triggers cannot fire a card-play function");

        player.orbs.set(1, new ThreadOrb(false, effect));
        ThreadOrbPatches.PlayCard.Prefix(player, card);
        check(AbstractDungeon.actionManager.cardQueue.size() == 2, "two threads each trigger once");
        AbstractDungeon.actionManager.cardQueue.clear();
        card.dontTriggerOnUseCard = true;
        ThreadOrbPatches.PlayCard.Prefix(player, card);
        check(AbstractDungeon.actionManager.cardQueue.isEmpty(), "suppressed card events do not trigger");
        card.dontTriggerOnUseCard = false;

        ThreadNetwork.forPlayer(player).destructThread(orb);
        AbstractCard draw = AbstractDungeon.actionManager.cardQueue.remove(0).card;
        draw.use(player, null);
        action = AbstractDungeon.actionManager.actions.remove(0);
        check(action instanceof DrawCardAction && action.amount == 2, "destruction draws 2");
        AbstractDungeon.actionManager.cardQueue.clear();
        ThreadOrbPatches.PlayCard.Prefix(player, card);
        check(AbstractDungeon.actionManager.cardQueue.size() == 1, "removed thread no longer responds");
    }

    private static void assertBlock(int total, int hits) {
        List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
        int actual = 0;
        check(actions.size() == hits, "one block gain per living enemy");
        for (AbstractGameAction action : actions) {
            check(action instanceof GainBlockAction, "construction only grants block");
            actual += action.amount;
        }
        check(actual == total, "correct total construction block");
        actions.clear();
    }

    private static void reset(AbstractPlayer player, int slots) {
        player.orbs.clear();
        player.powers.clear();
        player.cardInUse = null;
        player.maxOrbs = slots;
        for (int i = 0; i < slots; i++) { player.orbs.add(new EmptyOrbSlot()); }
        AbstractDungeon.actionManager = new GameActionManager();
    }

    private static void drainActions() {
        int budget = 300;
        while (!AbstractDungeon.actionManager.actions.isEmpty()) {
            AbstractGameAction action = AbstractDungeon.actionManager.actions.remove(0);
            while (!action.isDone && budget-- > 0) { action.update(); }
            check(action.isDone, "orb action queue terminates");
        }
    }

    private static AbstractMonster enemy() throws Exception {
        AbstractMonster enemy = ThreadCombatTest.bare(JawWorm.class);
        enemy.powers = new ArrayList<>();
        enemy.currentHealth = enemy.maxHealth = 100;
        return enemy;
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }

    private static final class Counter implements ThreadFunction {
        int destructs;
        public String getDisplayName() { return "counter"; }
        public List<AbstractCard> makePreviewCards() { return Collections.emptyList(); }
        public void onDestruct(AbstractPlayer player) { destructs++; }
    }
}
