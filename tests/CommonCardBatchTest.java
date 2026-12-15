package Ptilopsis.threads;

import Ptilopsis.cards.BranchPruning;
import Ptilopsis.cards.ContextSwitch;
import Ptilopsis.cards.GarbageCollection;
import Ptilopsis.cards.HardwareInterrupt;
import Ptilopsis.cards.SqrtDecomposition;
import Ptilopsis.powers.MasterTheoremPower;
import basemod.ReflectionHacks;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainEnergyAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.orbs.AbstractOrb;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class CommonCardBatchTest {
    static void run(AbstractPlayer player) throws Exception {
        List<AbstractMonster> enemies = AbstractDungeon.getMonsters().monsters;
        List<AbstractMonster> savedEnemies = new ArrayList<>(enemies);
        List<AbstractOrb> savedOrbs = new ArrayList<>(player.orbs);
        int savedSlots = player.maxOrbs;
        AbstractDungeon.actionManager = new GameActionManager();
        try {
            AbstractMonster first = enemy();
            AbstractMonster second = enemy();
            AbstractMonster third = enemy();
            enemies.clear();
            enemies.addAll(Arrays.asList(first, second, third));
            testSqrtDecomposition(player, first, second, third);
            testBranchPruning(player, first, second);
            testThreadCards(player, first);
        } finally {
            enemies.clear();
            enemies.addAll(savedEnemies);
            player.powers.clear();
            player.orbs.clear();
            player.orbs.addAll(savedOrbs);
            player.maxOrbs = savedSlots;
            AbstractDungeon.actionManager = new GameActionManager();
        }
        System.out.println("common_card_batch_ok");
    }

    private static void testSqrtDecomposition(AbstractPlayer player, AbstractMonster first,
            AbstractMonster second, AbstractMonster third) {
        SqrtDecomposition card = new SqrtDecomposition();
        check(card.baseDamage == 12 && card.baseMagicNumber == 7
                && card.target == AbstractCard.CardTarget.ALL_ENEMY, "base Sqrt Decomposition settings");
        player.powers.add(new StrengthPower(player, 2));
        player.powers.add(new WeakPower(player, 1, false));
        second.powers.add(new VulnerablePower(second, 1, false));

        first.isEscaping = true;
        card.applyPowers();
        check(card.multiDamage != null && card.magicNumber == 10 && card.isMagicNumberModified,
                "multi-enemy display uses the first living enemy with Vulnerable");
        card.calculateCardDamage(third);
        check(card.magicNumber == 6 && card.multiDamage[1] == 10 && card.multiDamage[2] == 6,
                "multi-enemy damage applies Strength, Weak, and individual Vulnerable");
        check(card.baseDamage == 12 && card.baseMagicNumber == 7, "AoE calculations preserve both base values");
        card.use(player, null);
        check(actions().size() == 1 && actions().get(0) instanceof DamageAllEnemiesAction,
                "multi-enemy play queues one native area attack");
        int[] queued = ReflectionHacks.getPrivate(actions().remove(0), DamageAllEnemiesAction.class, "damage");

        first.isEscaping = false;
        first.halfDead = true;
        third.currentHealth = 0;
        card.applyPowers();
        check(card.multiDamage == null && card.damage == 15
                && card.magicNumber == 7, "single-enemy preview excludes half-dead and zero-HP enemies");
        card.calculateCardDamage(first);
        check(card.damage == 15, "single-enemy calculation selects the actual survivor");
        card.use(player, null);
        assertDamage(second, 15);
        check(Arrays.equals(queued, new int[] {6, 10, 6}), "queued AoE uses its own damage snapshot");

        card.upgrade();
        card.upgrade();
        card.calculateCardDamage(null);
        check(card.timesUpgraded == 1 && card.baseDamage == 16 && card.baseMagicNumber == 10
                && card.damage == 20, "upgraded single hit uses 16 base damage");
        card.use(player, null);
        assertDamage(second, 20);
        third.currentHealth = third.maxHealth;
        card.use(player, null);
        queued = ReflectionHacks.getPrivate(actions().remove(0), DamageAllEnemiesAction.class, "damage");
        check(queued[1] == 13 && queued[2] == 9 && card.baseDamage == 16,
                "upgraded area hit uses 10 base damage per enemy");

        second.isDying = true;
        third.currentHealth = 0;
        card.use(player, null);
        check(actions().isEmpty(), "no attack is queued when there are no living enemies");
        second.isDying = false;
        first.halfDead = false;
        third.currentHealth = third.maxHealth;
        second.powers.clear();
        player.powers.clear();
    }

    private static void testBranchPruning(AbstractPlayer player, AbstractMonster first, AbstractMonster second)
            throws Exception {
        BranchPruning card = new BranchPruning();
        MasterTheoremPower theorem = ThreadCombatTest.bare(MasterTheoremPower.class);
        theorem.ID = MasterTheoremPower.POWER_ID;
        theorem.owner = first;
        theorem.amount = 5;
        first.powers.add(theorem);
        card.calculateCardDamage(first);
        check(card.damage == 12 && card.isDamageModified && card.baseDamage == 7,
                "Theorem contributes to the preview without changing base damage");

        player.powers.add(new StrengthPower(player, 2));
        player.powers.add(new WeakPower(player, 1, false));
        first.powers.add(new VulnerablePower(first, 1, false));
        card.calculateCardDamage(first);
        check(card.damage == 15 && card.baseDamage == 7, "stack bonus precedes native damage modifiers");
        theorem.amount = 3;
        card.calculateCardDamage(first);
        check(card.damage == 13, "the same target's preview reflects changed stacks");
        card.use(player, first);
        assertDamage(first, 13);
        card.calculateCardDamage(second);
        check(card.damage == 6, "switching targets discards the previous stack bonus");
        theorem.amount = 0;
        card.upgrade();
        card.calculateCardDamage(first);
        check(card.baseDamage == 10 && card.damage == 13, "upgraded attack ignores zero stacks");
        card.use(player, first);
        assertDamage(first, 13);
        first.powers.clear();
        player.powers.clear();
    }

    private static void testThreadCards(AbstractPlayer player, AbstractMonster enemy) {
        Counter leftFunction = new Counter();
        Counter rightFunction = new Counter();
        SlotProbe left = new SlotProbe(leftFunction);
        SlotProbe right = new SlotProbe(rightFunction);
        ThreadOrb emptyMutable = new ThreadOrb(true);
        EmptyOrbSlot emptySlot = new EmptyOrbSlot();
        player.maxOrbs = 4;
        player.orbs.clear();
        player.orbs.addAll(Arrays.asList(emptyMutable, right, left, emptySlot));
        for (int i = 0; i < player.orbs.size(); i++) {
            player.orbs.get(i).setSlot(i, player.maxOrbs);
        }
        check(left.hb.cX < right.hb.cX && right.hb.cX < emptyMutable.hb.cX,
                "native slot coordinates place the queue head on the right");

        HardwareInterrupt interrupt = new HardwareInterrupt();
        interrupt.use(player, enemy);
        assertDamage(enemy, 7);
        updateNextAction();
        check(leftFunction.effects == 1 && leftFunction.destructs == 0 && rightFunction.effects == 0
                && player.orbs.equals(Arrays.asList(emptyMutable, right, left, emptySlot)),
                "Hardware Interrupt fires only the leftmost effect and keeps the orb");
        interrupt.upgrade();
        check(interrupt.baseDamage == 10, "upgraded Hardware Interrupt damage");

        ContextSwitch contextSwitch = new ContextSwitch();
        contextSwitch.use(player, enemy);
        assertDamage(enemy, 4);
        updateNextAction();
        assertDraw();
        check(player.orbs.equals(Arrays.asList(left, emptyMutable, right, emptySlot))
                && left.hb.cX > emptyMutable.hb.cX && emptyMutable.hb.cX > right.hb.cX
                && right.slot == 2 && left.slot == 0 && player.orbs.size() == player.maxOrbs,
                "rotation updates the layout and keeps native empty slots at the end");
        check(leftFunction.effects == 1 && leftFunction.destructs == 0 && rightFunction.effects == 0
                && leftFunction.constructs == 0 && rightFunction.constructs == 0,
                "rotation never calls either lifecycle hook");
        contextSwitch.upgrade();
        check(contextSwitch.baseDamage == 7 && contextSwitch.cost == 0, "upgraded Context Switch settings");

        GarbageCollection garbage = new GarbageCollection();
        garbage.use(player, null);
        updateNextAction();
        assertEnergy(1);
        assertDraw();
        check(rightFunction.destructs == 1 && rightFunction.effects == 1 && right.isEmpty()
                && player.orbs.get(0) == left && player.orbs.get(1) == emptyMutable
                && player.orbs.get(2) instanceof EmptyOrbSlot && player.orbs.size() == 4,
                "Garbage Collection removes and destructs the current leftmost thread once");
        garbage.upgrade();
        garbage.use(player, null);
        updateNextAction();
        assertEnergy(2);
        assertDraw();
        check(player.orbs.get(0) == left && ThreadNetwork.threadCount(player) == 1,
                "an empty mutable Thread still grants energy when removed");

        ThreadNetwork network = ThreadNetwork.forPlayer(player);
        int layouts = left.layouts;
        network.rotateLeftToRight();
        check(player.orbs.get(0) == left && left.layouts == layouts, "one thread does not rotate");
        check(network.destructLeftmost() && leftFunction.destructs == 1 && !network.destructLeftmost(),
                "leftmost API reports success only while there is a thread to remove");
        network.rotateLeftToRight();
        garbage.use(player, null);
        updateNextAction();
        assertDraw();
        check(actions().isEmpty() && ThreadNetwork.threadCount(player) == 0,
                "native empty slots never grant energy");
    }

    private static void assertDamage(AbstractMonster target, int expected) {
        AbstractGameAction action = actions().remove(0);
        check(action instanceof DamageAction && action.target == target, "attack targets expected enemy");
        DamageInfo info = ReflectionHacks.getPrivate(action, DamageAction.class, "info");
        check(info.output == expected, "expected damage " + expected + ", got " + info.output);
    }

    private static void assertDraw() {
        AbstractGameAction action = actions().remove(0);
        check(action instanceof DrawCardAction && action.amount == 1, "queue exactly one card draw");
    }

    private static void assertEnergy(int expected) {
        AbstractGameAction action = actions().remove(0);
        check(action instanceof GainEnergyAction, "successful destruction queues energy before drawing");
        int energy = ReflectionHacks.getPrivate(action, GainEnergyAction.class, "energyGain");
        check(energy == expected, "destruction grants the expected energy");
    }

    private static void updateNextAction() {
        AbstractGameAction action = actions().remove(0);
        action.update();
        action.update();
        check(action.isDone, "thread action completes once");
    }

    private static List<AbstractGameAction> actions() {
        return AbstractDungeon.actionManager.actions;
    }

    private static AbstractMonster enemy() throws Exception {
        AbstractMonster monster = ThreadCombatTest.bare(JawWorm.class);
        monster.currentHealth = monster.maxHealth = 100;
        monster.powers = new ArrayList<>();
        return monster;
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }

    private static final class SlotProbe extends ThreadOrb {
        int slot;
        int layouts;

        SlotProbe(ThreadFunction function) { super(false, function); }

        @Override public void setSlot(int slot, int maxSlots) {
            super.setSlot(slot, maxSlots);
            this.slot = slot;
            this.layouts++;
        }
    }

    private static final class Counter implements ThreadFunction {
        int constructs;
        int destructs;
        int effects;

        @Override public String getDisplayName() { return "counter"; }
        @Override public List<AbstractCard> makePreviewCards() { return Collections.emptyList(); }
        @Override public void onConstruct(AbstractPlayer player) { constructs++; }
        @Override public void triggerDestructEffect(AbstractPlayer player) { effects++; }
        @Override public void onDestruct(AbstractPlayer player) {
            destructs++;
            ThreadFunction.super.onDestruct(player);
        }
    }
}
