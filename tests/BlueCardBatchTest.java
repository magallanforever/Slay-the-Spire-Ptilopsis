package Ptilopsis.threads;

import Ptilopsis.actions.ApplyMasterTheoremAction;
import Ptilopsis.cards.ClockSync;
import Ptilopsis.cards.DistributedStrike;
import Ptilopsis.cards.RecursiveSpread;
import Ptilopsis.cards.StackOverflow;
import Ptilopsis.patches.CalcificationBlockPatch;
import Ptilopsis.patches.ThreadOrbPatches;
import Ptilopsis.powers.BigConstantPower;
import Ptilopsis.powers.ClockSyncPower;
import Ptilopsis.powers.MasterTheoremPower;
import Ptilopsis.threads.effects.CalcificationThreadEffect;
import basemod.BaseMod;
import basemod.abstracts.DynamicVariable;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.MonsterGroup;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.orbs.AbstractOrb;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.ArtifactPower;
import com.megacrit.cardcrawl.powers.DexterityPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.FrailPower;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.stances.NeutralStance;
import com.megacrit.cardcrawl.vfx.TintEffect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class BlueCardBatchTest {
    static void run() throws Exception {
        for (String icon : new String[] {"focus", "poison", "artifact", "dexterity", "frail"}) {
            TextureRegion region = new TextureRegion(ImageMaster.WHITE_SQUARE_IMG);
            AbstractPower.atlas.addRegion("48/" + icon, region);
            AbstractPower.atlas.addRegion("128/" + icon, region);
        }
        AbstractPlayer savedPlayer = AbstractDungeon.player;
        GameActionManager savedActions = AbstractDungeon.actionManager;
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        AbstractRoom.RoomPhase savedPhase = room.phase;
        MonsterGroup savedMonsters = room.monsters;
        ProbePlayer player = ThreadCombatTest.bare(ProbePlayer.class);
        player.isPlayer = true;
        player.currentHealth = player.maxHealth = 100;
        player.hb = new Hitbox(10, 10);
        player.powers = new ArrayList<>();
        player.relics = new ArrayList<>();
        player.orbs = new ArrayList<>();
        player.hand = new CardGroup(CardGroup.CardGroupType.HAND);
        player.stance = new NeutralStance();
        AbstractDungeon.player = player;
        AbstractDungeon.actionManager = new GameActionManager();
        try {
            testDistributedStrike(player);
            testStackOverflow(player);
            testRecursiveSpread(player);
            testClockSync(player);
        } finally {
            room.phase = savedPhase;
            room.monsters = savedMonsters;
            AbstractDungeon.player = savedPlayer;
            AbstractDungeon.actionManager = savedActions;
        }
        System.out.println("blue_card_batch_ok");
    }

    private static void testDistributedStrike(AbstractPlayer player) throws Exception {
        ProbeEnemy enemy = enemy(100);
        setEnemies(enemy);
        DistributedStrike card = new DistributedStrike();
        List<AbstractCard> history = AbstractDungeon.actionManager.cardsPlayedThisCombat;
        DynamicVariable hits = BaseMod.cardDynamicVariableMap.get("Ptilopsis:M");
        history.add(new RecursiveSpread());
        card.applyPowers();
        equal(1, hits.value(card), "no Powers gives a preview of one hit");
        card.use(player, enemy);
        drainActions();
        equal(1, enemy.hits, "no Powers gives one hit");
        equal(94, enemy.currentHealth, "base hit deals six damage");

        ClockSync power = new ClockSync();
        history.add(power);
        history.add(power);
        history.add(card);
        card.applyPowers();
        equal(3, hits.value(card), "hand preview counts Power plays, including repeats");
        AbstractDungeon.actionManager.cardsPlayedThisTurn.clear();
        card.upgrade();
        card.calculateCardDamage(enemy);
        equal(3, hits.value(card), "targeted preview uses combat history across turns");
        equal(1, hits.baseValue(card), "preview keeps one base hit");
        history.add(new ClockSync());
        card.use(player, enemy);
        drainActions();
        equal(5, enemy.hits, "use reads the current Power count again");
        equal(62, enemy.currentHealth, "four upgraded hits deal eight each");

        AbstractDungeon.getCurrRoom().phase = AbstractRoom.RoomPhase.COMPLETE;
        card.applyPowers();
        equal(1, hits.value(card), "outside combat, stale history is ignored");
        AbstractDungeon.getCurrRoom().phase = AbstractRoom.RoomPhase.COMBAT;
        history.clear();
    }

    private static void testStackOverflow(AbstractPlayer player) throws Exception {
        ProbeEnemy first = enemy(100);
        ProbeEnemy second = enemy(100);
        setEnemies(first, second);
        setSlots(player, 2);
        StackOverflow card = new StackOverflow();
        card.calculateCardDamage(null);
        card.use(player, null);
        drainActions();
        equal(90, first.currentHealth, "no Thread gives one hit on the first enemy");
        equal(90, second.currentHealth, "no Thread gives one hit on the second enemy");

        ThreadNetwork network = ThreadNetwork.forPlayer(player);
        network.createEmptyMutableSlot();
        AbstractOrb survivor = player.orbs.get(0);
        network.installReadOnly(new ProbeFunction() {
            @Override public void onDestruct(AbstractPlayer owner) {
                equal(76, first.currentHealth, "first upgraded hit resolves before destruction");
                equal(76, second.currentHealth, "first upgraded hit targets all enemies");
            }
        });
        ThreadOrb leftmost = (ThreadOrb) player.orbs.get(1);
        card.upgrade();
        card.calculateCardDamage(null);
        card.use(player, null);
        card.multiDamage[0] = 99;
        drainActions();
        equal(62, first.currentHealth, "repeat uses the captured damage on the first enemy");
        equal(62, second.currentHealth, "repeat hits the second enemy for the same amount");
        equal(3, first.hits, "only one extra hit is queued");
        check(leftmost.isEmpty() && player.orbs.get(0) == survivor, "only the leftmost Thread is removed");

        first.currentHealth = second.currentHealth = 1;
        card.calculateCardDamage(null);
        card.use(player, null);
        drainActions();
        equal(4, first.hits, "a lethal first hit ends the attack");
        check(player.orbs.get(0) == survivor, "lethal damage leaves the Thread in its slot");
    }

    private static void testRecursiveSpread(AbstractPlayer player) throws Exception {
        ProbeEnemy target = enemy(100);
        ProbeEnemy other = enemy(100);
        ProbeEnemy artifact = enemy(100);
        ProbeEnemy escaped = enemy(100);
        escaped.isEscaping = true;
        setEnemies(target, other, artifact, escaped);
        player.powers.add(new FocusPower(player, 5));
        player.powers.add(new BigConstantPower(player));
        artifact.powers.add(new ArtifactPower(artifact, 1));

        RecursiveSpread card = new RecursiveSpread();
        check(card.exhaust, "Recursive Spread Exhausts");
        card.use(player, target);
        drainActions();
        equal(0, stacks(other, MasterTheoremPower.POWER_ID), "a target with no theorem spreads nothing");
        equal(1, stacks(artifact, ArtifactPower.POWER_ID), "no theorem leaves Artifact intact");

        card.use(player, target);
        target.powers.add(new MasterTheoremPower(target, player, 5));
        drainActions();
        equal(5, stacks(target, MasterTheoremPower.POWER_ID), "multi-target spread preserves the source stacks");
        equal(14, stacks(other, MasterTheoremPower.POWER_ID), "round down before Focus and Big Constant");
        equal(0, stacks(artifact, MasterTheoremPower.POWER_ID), "Artifact blocks the native debuff action");
        equal(0, stacks(artifact, ArtifactPower.POWER_ID), "the blocked spread consumes Artifact");
        equal(0, stacks(escaped, MasterTheoremPower.POWER_ID), "escaped enemies are excluded");

        RecursiveSpread upgraded = new RecursiveSpread();
        upgraded.upgrade();
        upgraded.use(player, target);
        drainActions();
        equal(34, stacks(other, MasterTheoremPower.POWER_ID), "only the new application is amplified");
        equal(20, stacks(artifact, MasterTheoremPower.POWER_ID), "upgraded spread reaches all other living enemies");

        setEnemies(target, escaped);
        card.use(player, target);
        drainActions();
        equal(21, stacks(target, MasterTheoremPower.POWER_ID), "single target adds (ceil(5/2) + 5) * 2");
        upgraded.use(player, target);
        drainActions();
        equal(73, stacks(target, MasterTheoremPower.POWER_ID), "upgraded single target adds (21 + 5) * 2");
        player.powers.clear();
        card.use(player, target);
        drainActions();
        equal(110, stacks(target, MasterTheoremPower.POWER_ID), "unmodified single target rounds up");
        upgraded.use(player, target);
        drainActions();
        equal(220, stacks(target, MasterTheoremPower.POWER_ID), "unmodified upgraded spread doubles stacks");
    }

    private static void testClockSync(AbstractPlayer player) throws Exception {
        ProbeEnemy target = enemy(100);
        setEnemies(target);
        setSlots(player, 0);
        ClockSync card = new ClockSync();
        card.use(player, null);
        drainActions();
        equal(2, stacks(player, FocusPower.POWER_ID), "base Clock Sync grants two Focus");
        equal(3, stacks(player, ClockSyncPower.POWER_ID), "base Clock Sync grants three stacks");
        AbstractDungeon.actionManager.addToBottom(new ApplyMasterTheoremAction(player, target, 3));
        drainActions();
        equal(5, stacks(target, MasterTheoremPower.POWER_ID), "Clock Sync Focus increases normal theorem application");

        ThreadNetwork network = ThreadNetwork.forPlayer(player);
        network.installReadOnly(new ProbeFunction());
        check(actions().isEmpty() && player.orbs.isEmpty(), "zero slots give no construction or Block action");
        setSlots(player, 2);
        network.installNewMutable(new ProbeFunction());
        check(actions().isEmpty(), "occupied Mutable Threads give no Block on insertion");
        network.installReadOnly(new ProbeFunction());
        drainActions();
        equal(3, player.currentBlock, "fixed Thread construction grants Block");

        card.upgrade();
        card.use(player, null);
        drainActions();
        equal(5, stacks(player, FocusPower.POWER_ID), "upgraded Clock Sync adds three Focus");
        equal(7, stacks(player, ClockSyncPower.POWER_ID), "upgraded Clock Sync adds four stacks");
        String tooltip = player.getPower(ClockSyncPower.POWER_ID).description;
        check(tooltip.contains("#y7 Block whenever you Construct a fixed Thread."), "tooltip reflects current stacks");
        network.installReadOnly(new CalcificationThreadEffect(false));
        equal(3, player.currentBlock, "full slots defer fixed Thread construction");
        drainActions();
        equal(11, player.currentBlock, "replacement grants seven Block plus Calcification exactly once");
        ThreadOrb replacement = (ThreadOrb) player.orbs.get(1);
        ThreadOrbPatches.ChannelOrb.Postfix(player, replacement);
        check(actions().isEmpty(), "repeated notification cannot grant Block again");

        player.powers.add(new DexterityPower(player, 5));
        player.powers.add(new FrailPower(player, 1, false));
        Collections.sort(player.powers);
        network.installReadOnly(new ProbeFunction());
        drainActions();
        equal(21, player.currentBlock, "Dexterity and Frail modify Block before Calcification");

        setSlots(player, 1);
        network.installReadOnly(new ProbeFunction() {
            @Override public void onConstruct(AbstractPlayer owner) { network.destructLeftmost(); }
        });
        drainActions();
        equal(30, player.currentBlock, "a fixed Thread that removes itself still grants Block once");
        equal(0, ThreadNetwork.threadCount(player), "self-removing construction leaves the slot empty");
    }

    private static void setSlots(AbstractPlayer player, int slots) {
        player.orbs.clear();
        player.maxOrbs = slots;
        for (int i = 0; i < slots; i++) {
            player.orbs.add(new EmptyOrbSlot());
        }
    }

    private static void setEnemies(AbstractMonster... enemies) {
        AbstractDungeon.getCurrRoom().monsters = new MonsterGroup(enemies);
    }

    private static ProbeEnemy enemy(int health) throws Exception {
        ProbeEnemy enemy = ThreadCombatTest.bare(ProbeEnemy.class);
        enemy.currentHealth = enemy.maxHealth = health;
        enemy.powers = new ArrayList<>();
        enemy.hb = new Hitbox(10, 10);
        enemy.tint = new TintEffect();
        return enemy;
    }

    private static List<AbstractGameAction> actions() {
        return AbstractDungeon.actionManager.actions;
    }

    private static void drainActions() {
        int budget = 300;
        while (!actions().isEmpty()) {
            AbstractGameAction action = actions().remove(0);
            while (!action.isDone && budget-- > 0) {
                action.update();
            }
            check(action.isDone, "native combat action queue terminates");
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

    private static class ProbeFunction implements ThreadFunction {
        @Override public String getDisplayName() { return "test thread"; }
        @Override public List<AbstractCard> makePreviewCards() { return Collections.emptyList(); }
    }

    private static final class ProbePlayer extends ThreadCombatTest.ProbeOrbPlayer {
        @Override public void addBlock(int amount) {
            // The headless runner does not inject ModTheSpire patches.
            int[] block = {amount};
            CalcificationBlockPatch.Prefix(this, block);
            this.currentBlock += block[0];
        }
    }

    private static final class ProbeEnemy extends JawWorm {
        int hits;
        private ProbeEnemy() { super(0, 0); }
        @Override public void applyPowers() { }
        @Override public void damage(DamageInfo info) {
            this.hits++;
            this.currentHealth -= info.output;
            this.isDying = this.currentHealth <= 0;
        }
    }
}
